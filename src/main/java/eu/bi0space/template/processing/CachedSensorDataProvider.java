/*
 * Copyright (c) 2024 Fraunhofer IOSB, eine rechtlich nicht selbstaendige
 * Einrichtung der Fraunhofer-Gesellschaft zur Foerderung der angewandten
 * Forschung e.V.
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * http://www.apache.org/licenses/LICENSE-2.0
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package eu.bi0space.template.processing;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import de.fraunhofer.iosb.ilt.faaast.service.util.EncodingHelper;
import de.fraunhofer.iosb.ilt.faaast.service.util.StringHelper;
import eu.bi0space.aas.templating.model.expression.TimeSeriesValue;
import eu.bi0space.aas.templating.model.expression.Value;
import eu.bi0space.template.processing.config.DCOFConfig;
import eu.bi0space.template.processing.model.SensorLink;
import eu.bi0space.template.processing.model.SensorLinkType;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import org.eclipse.digitaltwin.aas4j.v3.model.OperationVariable;
import org.eclipse.digitaltwin.aas4j.v3.model.Property;


/**
 * Provides the means to fetch sensor data from Data Collection & Observation Framework (DCOF) and ses caching to not
 * fetch the same data multiple times.
 */
public class CachedSensorDataProvider {

    private final Instant start;
    private final Instant end;
    private final DCOFConfig config;
    private final Map<SensorLink, TimeSeriesValue> sensorData = new HashMap<>();
    private final ObjectMapper mapper = new ObjectMapper().registerModule(new SimpleModule().addDeserializer(Map.class, new SensorDataDeserializer()));

    private CachedSensorDataProvider(Instant start, Instant end, DCOFConfig config) {
        this.start = start;
        this.end = end;
        this.config = config;
    }


    /**
     * Gets a cached provider to fetch sensor data from DCOF.
     *
     * @param start start the of the data to fetch
     * @param end end the of the data to fetch
     * @param config the configuration
     * @return a provider that can be called to fetch the actual data
     */
    public static Function<OperationVariable[], Value> getNewCachedProvider(Instant start, Instant end, DCOFConfig config) {
        CachedSensorDataProvider provider = new CachedSensorDataProvider(start, end, config);
        return x -> {
            if (Objects.isNull(x) || x.length == 0) {
                return new TimeSeriesValue(Map.of());
            }
            if (x.length != 2) {
                throw new IllegalArgumentException(String.format("invalid number of arguments (expected: 2, actual: %d)", x.length));
            }
            String sensorId = getArgumentByName(x, "id");
            String propertyName = getArgumentByName(x, "property");

            SensorLink sensorLink = new SensorLink(SensorLinkType.HTTP_POLL, sensorId, propertyName);

            return provider.getSensorData(sensorLink);
        };
    }


    private static String getArgumentByName(OperationVariable[] x, String argumentName) {
        return Arrays.stream(x).toList().stream()
                .filter(Objects::nonNull)
                .map(OperationVariable::getValue)
                .filter(value -> Objects.equals(argumentName, value.getIdShort()))
                .filter(Property.class::isInstance)
                .map(Property.class::cast)
                .map(Property::getValue)
                .filter(value -> !StringHelper.isBlank(value))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(String.format("invalid sensor argument: expected: %s, actual: %s", argumentName, Arrays.toString(x))));
    }


    private TimeSeriesValue getSensorData(SensorLink sensorLink) {
        if (!sensorData.containsKey(sensorLink)) {
            sensorData.put(sensorLink, fetchSensorData(sensorLink));
        }
        return sensorData.get(sensorLink);
    }


    private TimeSeriesValue fetchSensorData(SensorLink sensorLink) {
        URI uri = URI.create(String.format("%s/%s/measurements?property=%s&start=%s&end=%s",
                stripRight(config.restEndpoint(), "/"),
                EncodingHelper.urlEncode(sensorLink.sensorId()),
                EncodingHelper.urlEncode(sensorLink.property()),
                EncodingHelper.urlEncode(DateTimeFormatter.ISO_INSTANT.format(start)),
                EncodingHelper.urlEncode(DateTimeFormatter.ISO_INSTANT.format(end))));
        HttpRequest request = HttpRequest.newBuilder()
                .uri(uri)
                .GET()
                .build();
        HttpResponse<String> response;
        String failureMessage = String.format("failed to read sensor data (uri: %s)", uri);
        try (HttpClient client = HttpClient.newHttpClient()) {
            response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200) {
                return parseTimeSeries(response.body());
            }
            else {
                throw new RuntimeException(String.format("failed to read sensor data (uri: %s, status code: %d, response: %s)",
                        uri,
                        response.statusCode(),
                        response.body()));
            }
        }
        catch (IOException e) {
            throw new RuntimeException(failureMessage, e);
        }
        catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(failureMessage, e);
        }
    }

    static class SensorDataDeserializer extends JsonDeserializer<Map<Instant, Double>> {
        private static final DateTimeFormatter formatter = DateTimeFormatter.ISO_OFFSET_DATE_TIME;

        @Override
        public Map<Instant, Double> deserialize(JsonParser parser, DeserializationContext context) throws IOException {
            Map<Instant, Double> map = new HashMap<>();
            JsonNode node = parser.getCodec().readTree(parser);
            for (JsonNode objNode: node) {
                String timeStr = objNode.get("time").asText();
                Double value = objNode.get("value").asDouble();
                Instant instant = formatter.parse(timeStr, Instant::from);
                map.put(instant, value);
            }
            return map;
        }
    }

    private TimeSeriesValue parseTimeSeries(String timeSeriesString) {
        try {
            return new TimeSeriesValue(mapper.readValue(timeSeriesString, new TypeReference<Map<Instant, Double>>() {}));
        }
        catch (JsonProcessingException e) {
            throw new RuntimeException(String.format("failed to parse sensor data (rawData: %s)", timeSeriesString), e);
        }
    }


    private String stripRight(String s, String suffix) {
        return s.endsWith(suffix) ? s.substring(0, s.length() - 1) : s;
    }

}

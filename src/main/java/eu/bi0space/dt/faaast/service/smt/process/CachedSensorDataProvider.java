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
package eu.bi0space.dt.faaast.service.smt.process;

import static java.util.Optional.ofNullable;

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
import eu.bi0space.aas.templating.model.expression.value.DateTimeValue;
import eu.bi0space.aas.templating.model.expression.value.TimeSeriesValue;
import eu.bi0space.aas.templating.model.expression.value.Value;
import eu.bi0space.dt.faaast.service.smt.process.config.DCOFConfig;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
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
    private final Map<String, Map<Instant, Double>> sensorData = new HashMap<>();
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
            String sensorId = getSensorId(x);
            if (StringHelper.isBlank(sensorId)) {
                throw new IllegalArgumentException(String.format("invalid sensorId (expected: non-empty, actual: %s)", sensorId));
            }
            // TODO accept two parameters: id, property
            return new TimeSeriesValue(provider.getSensorData(sensorId).entrySet().stream()
                    .collect(Collectors.toMap(
                            measurement -> new DateTimeValue(LocalDateTime.ofInstant(measurement.getKey(), ZoneOffset.UTC)),
                            Map.Entry::getValue)));
        };
    }


    private static String getSensorId(OperationVariable[] x) {
        if (x.length != 1) {
            throw new IllegalArgumentException(String.format("invalid number of arguments (expected: 1, actual: %d)", x.length));
        }
        OperationVariable input = x[0];
        if (Objects.isNull(input) || Objects.isNull(input.getValue())) {
            throw new IllegalArgumentException("invalid input: null");
        }
        if (!Objects.equals("id", input.getValue().getIdShort())) {
            throw new IllegalArgumentException(String.format("invalid argument name(expected: id, actual: %s)", input.getValue().getIdShort()));
        }
        if (!(input.getValue() instanceof Property)) {
            throw new IllegalArgumentException(String.format("invalid argument type(expected: Property, actual: %s)", input.getValue().getClass().getSimpleName()));
        }
        return ((Property) input.getValue()).getValue();
    }


    private Map<Instant, Double> getSensorData(String sensorID) {
        if (!sensorData.containsKey(sensorID)) {
            sensorData.put(sensorID, fetchSensorData(sensorID));
        }
        return sensorData.get(sensorID);
    }


    private Map<Instant, Double> fetchSensorData(String sensorId) {
        URI uri = URI.create(String.format("%s/measurements?sensor=%s&start=%s&end=%s",
                stripRight(config.restEndpoint(), "/"),
                EncodingHelper.urlEncode(sensorId),
                EncodingHelper.urlEncode(DateTimeFormatter.ISO_INSTANT.format(start)),
                EncodingHelper.urlEncode(DateTimeFormatter.ISO_INSTANT.format(end))));
        HttpRequest request = HttpRequest.newBuilder()
                .uri(uri)
                .GET()
                .build();
        HttpResponse<String> response = null;
        try (HttpClient client = HttpClient.newHttpClient()) {
            response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200) {
                return mapper.readValue(response.body(), new TypeReference<Map<Instant, Double>>() {});
            }
            else {
                throw new RuntimeException(String.format("failed to read sensor data (sensorID: %s, status code: %d, response: %s)",
                        sensorId,
                        response.statusCode(),
                        response.body()));
            }
        }
        catch (JsonProcessingException e) {
            throw new RuntimeException(String.format("failed to parse sensor data (sensorID: %s, rawData: %s)", sensorId,
                    ofNullable(response).map(HttpResponse::body).orElse(null)), e);
        }
        catch (IOException e) {
            throw new RuntimeException(String.format("failed to read sensor data (uri: %s, sensorID: %s)", uri, sensorId), e);
        }
        catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(String.format("failed to read sensor data (uri: %s, sensorID: %s)", uri, sensorId), e);
        }
    }


    private String stripRight(String s, String suffix) {
        return s.endsWith(suffix) ? s.substring(0, s.length() - 1) : s;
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
}

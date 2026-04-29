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
package eu.bi0space.dt.faaast.service.smt.process.v02;

import static eu.bi0space.dt.faaast.service.smt.process.v02.Constants.PROCESS_SERVICES_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.v02.Constants.QUALIFIER_EXPRESSION;
import static eu.bi0space.dt.faaast.service.smt.process.v02.Constants.QUALIFIER_EXPRESSION_TYPE;
import static eu.bi0space.dt.faaast.service.smt.process.v02.Constants.QUALIFIER_PROPERTY_SOURCE_SEMANTIC_ID;
import static eu.bi0space.dt.faaast.service.smt.process.v02.Constants.QUALIFIER_PROPERTY_SOURCE_TYPE_SENSOR_ID;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import de.fraunhofer.iosb.ilt.faaast.service.ServiceContext;
import de.fraunhofer.iosb.ilt.faaast.service.model.SubmodelElementIdentifier;
import de.fraunhofer.iosb.ilt.faaast.service.model.api.request.submodel.InvokeOperationSyncRequest;
import de.fraunhofer.iosb.ilt.faaast.service.model.api.response.submodel.InvokeOperationSyncResponse;
import de.fraunhofer.iosb.ilt.faaast.service.model.exception.ResourceNotFoundException;
import de.fraunhofer.iosb.ilt.faaast.service.util.DeepCopyHelper;
import de.fraunhofer.iosb.ilt.faaast.service.util.EncodingHelper;
import de.fraunhofer.iosb.ilt.faaast.service.util.EnvironmentHelper;
import de.fraunhofer.iosb.ilt.faaast.service.util.ReferenceBuilder;
import de.fraunhofer.iosb.ilt.faaast.service.util.ReferenceHelper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.eclipse.digitaltwin.aas4j.v3.model.KeyTypes;
import org.eclipse.digitaltwin.aas4j.v3.model.Operation;
import org.eclipse.digitaltwin.aas4j.v3.model.OperationVariable;
import org.eclipse.digitaltwin.aas4j.v3.model.Property;
import org.eclipse.digitaltwin.aas4j.v3.model.QualifierKind;
import org.eclipse.digitaltwin.aas4j.v3.model.Reference;
import org.eclipse.digitaltwin.aas4j.v3.model.Submodel;
import org.eclipse.digitaltwin.aas4j.v3.model.SubmodelElement;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultOperationVariable;


/**
 * Evaluates formulas.
 */
public class FormulaEvaluator {
    private static final Pattern REGEX_AGGREGATE_FUNCTION = Pattern.compile("(?<function>[A-Z]{3,})\\((?<data>\\$\\{.*\\})(?<arguments>(,\\s*[^,])*)\\)");
    private static final Pattern REGEX_PATH_EXP = Pattern.compile("\\$\\{path:(?<path>.+)\\}");
    private static final Pattern REGEX_SERVICE_EXP = Pattern.compile("\\$\\{service:(?<service>.+):(?<parameter>.+)\\}");
    private static final Pattern REGEX_SENSOR_EXP = Pattern.compile("\\$\\{sensor:(?<sensor>.+)\\}");

    private final Map<String, BiFunction<Map<Instant, Double>, List<String>, Double>> AGGREGATE_FUNCTIONS = Map.of(
            "MAX", this::evalMax,
            "INTEGRAL", this::evalIntegral);

    private final Map<Pattern, BiFunction<String, Map<String, String>, Map<Instant, Double>>> BULK_DATA_EXPRESSIONS = Map.of(
            REGEX_PATH_EXP, this::evalPathExpression,
            REGEX_SENSOR_EXP, this::evalSensorExpression);

    private final ServiceContext serviceContext;
    private final ProcessSubmodelTemplateProcessorConfig config;
    private final Submodel processSubmodel;
    private final Instant start;
    private final Instant end;
    private final Map<String, Map<Instant, Double>> sensorData = new HashMap<>();
    private final Map<String, List<SubmodelElement>> serviceData = new HashMap<>();
    private final ObjectMapper mapper;

    private FormulaEvaluator(
            ServiceContext serviceContext,
            ProcessSubmodelTemplateProcessorConfig config,
            Submodel processSubmodel,
            Instant start,
            Instant end) {
        this.serviceContext = serviceContext;
        this.config = config;
        this.processSubmodel = processSubmodel;
        this.start = start;
        this.end = end;
        this.mapper = new ObjectMapper();
        SimpleModule module = new SimpleModule();
        module.addDeserializer(Map.class, new SensorDataDeserializer());
        mapper.registerModule(module);
    }


    /**
     * Evaluate a set of forumals for a batch template. Data from sensors and services a cached so that they are fetched
     * only once.
     *
     * @param serviceContext the service context
     * @param config the configuration
     * @param processSubmodel the submodel of the process the batch belongs to
     * @param start start time of the batch
     * @param end end time of the batch
     * @param formulas the formulas to evaluate
     * @return the evaluated formulas
     */
    public static Map<String, Double> eval(
                                           ServiceContext serviceContext,
                                           ProcessSubmodelTemplateProcessorConfig config,
                                           Submodel processSubmodel,
                                           Instant start,
                                           Instant end,
                                           Set<String> formulas) {
        FormulaEvaluator formulaEvaluator = new FormulaEvaluator(serviceContext, config, processSubmodel, start, end);
        return formulas.stream().collect(Collectors.toMap(x -> x, x -> formulaEvaluator.eval(x)));
    }


    private double eval(String formula) {
        if (REGEX_AGGREGATE_FUNCTION.asMatchPredicate().test(formula)) {
            return evalAggregateFunction(formula);
        }
        if (REGEX_SERVICE_EXP.asMatchPredicate().test(formula)) {
            return evalServiceExpression(formula);
        }
        throw new IllegalArgumentException(String.format("unsupported formula (formula: %s)", formula));
    }


    private double evalAggregateFunction(String formula) {
        Matcher matcher = REGEX_AGGREGATE_FUNCTION.matcher(formula);
        if (matcher.matches()) {
            String function = matcher.group("function");
            String content = matcher.group("data");
            String arguments = matcher.group("arguments");
            List<String> parsedArguments = Objects.nonNull(arguments)
                    ? Stream.of(arguments.split(","))
                            .map(x -> x.replaceAll(",", ""))
                            .map(x -> x.trim())
                            .filter(x -> !x.isBlank())
                            .toList()
                    : List.of();
            if (!AGGREGATE_FUNCTIONS.containsKey(function)) {
                throw new RuntimeException(String.format("unsupported function encountered (function: %s)", function));
            }
            return AGGREGATE_FUNCTIONS.get(function).apply(evalBulkDataExpression(content), parsedArguments);
        }
        throw new IllegalArgumentException(String.format("not a valid function (fomula: %s)", formula));
    }


    private SubmodelElement getInputVariableValue(SubmodelElement element) {
        if (element instanceof Property property) {
            if (Objects.isNull(element.getQualifiers()) || element.getQualifiers().isEmpty()) {
                return element;
            }
            Optional<String> expression = property.getQualifiers().stream()
                    .filter(x -> x.getKind() == QualifierKind.VALUE_QUALIFIER)
                    .filter(x -> ReferenceHelper.equals(x.getSemanticId(), QUALIFIER_EXPRESSION))
                    .filter(x -> Objects.equals(x.getType(), QUALIFIER_EXPRESSION_TYPE))
                    .map(x -> x.getValue())
                    .findFirst();
            if (expression.isPresent()) {
                Property result = DeepCopyHelper.deepCopyAny(property, Property.class);
                result.setValue(Double.toString(eval(expression.get())));
                return result;
            }
        }
        return element;
    }


    private double evalServiceExpression(String expression) {
        Matcher matcher = REGEX_SERVICE_EXP.matcher(expression);
        if (matcher.matches()) {
            String service = matcher.group("service");
            String parameter = matcher.group("parameter");
            try {
                if (!serviceData.containsKey(service)) {
                    Reference serviceReference = new ReferenceBuilder()
                            .submodel(processSubmodel)
                            .element(PROCESS_SERVICES_ID_SHORT, KeyTypes.SUBMODEL_ELEMENT_COLLECTION)
                            .element(service, KeyTypes.OPERATION)
                            .build();
                    Operation operation = EnvironmentHelper.resolve(serviceReference, processSubmodel, Operation.class);
                    InvokeOperationSyncResponse response = serviceContext.execute(InvokeOperationSyncRequest.builder()
                            .submodelId(processSubmodel.getId())
                            .path(SubmodelElementIdentifier.fromReference(serviceReference).getIdShortPath().toString())
                            .inputArguments(operation.getInputVariables().stream()
                                    .map(x -> new DefaultOperationVariable.Builder()
                                            .value(getInputVariableValue(x.getValue()))
                                            .build())
                                    .map(OperationVariable.class::cast)
                                    .toList())
                            .build());
                    if (!response.getStatusCode().isSuccess() || !response.getPayload().getSuccess()) {
                        throw new RuntimeException(String.format("failed to invoke service (service: %s)", service));
                    }
                    List<SubmodelElement> operationResult = response.getPayload().getOutputArguments().stream().map(OperationVariable::getValue).toList();
                    serviceData.put(service, operationResult);
                }
                return Double.parseDouble(serviceData.get(service).stream()
                        .filter(x -> Objects.equals(x.getIdShort(), parameter))
                        .filter(Property.class::isInstance)
                        .map(Property.class::cast)
                        .map(Property::getValue)
                        .findFirst()
                        .orElseThrow(() -> new IllegalArgumentException(
                                String.format("invalid path expression - service did not returned expected output argument(expression: %s, output argument: %s)",
                                        expression,
                                        parameter))));
            }
            catch (ResourceNotFoundException e) {
                throw new IllegalArgumentException(
                        String.format("invalid path expression (expression: %s, reason: %s)",
                                expression,
                                e.getMessage()),
                        e);
            }
        }
        throw new IllegalArgumentException(String.format("invalid service expression (expression: %s)", expression));
    }


    private Map<Instant, Double> evalBulkDataExpression(String expression) {
        for (var dataExpression: BULK_DATA_EXPRESSIONS.entrySet()) {
            Matcher matcher = dataExpression.getKey().matcher(expression);
            if (matcher.matches()) {
                Map<String, String> regexGroupValues = matcher.namedGroups().keySet().stream().collect(Collectors.toMap(x -> x, x -> matcher.group(x)));
                return dataExpression.getValue().apply(expression, regexGroupValues);
            }
        }
        throw new RuntimeException(String.format("unsupported data expression encountered (expression: %s)", expression));
    }


    private Map<Instant, Double> evalPathExpression(String expression, Map<String, String> matches) {
        String path = matches.get("path");
        try {
            // resolve path and fetch data            
            Property referredProperty = EnvironmentHelper.resolve(
                    new ReferenceBuilder()
                            .submodel(processSubmodel)
                            .idShortPath(path)
                            .build(),
                    processSubmodel,
                    Property.class);
            if (Objects.isNull(referredProperty.getQualifiers()) || referredProperty.getQualifiers().isEmpty()) {
                throw new IllegalArgumentException(
                        String.format("invalid path expression (expression: %s, reason: referred process property is not a sensor property)", expression));
            }
            String sensorID = referredProperty.getQualifiers().stream()
                    .filter(x -> x.getKind() == QualifierKind.VALUE_QUALIFIER)
                    .filter(x -> ReferenceHelper.equals(x.getSemanticId(), QUALIFIER_PROPERTY_SOURCE_SEMANTIC_ID))
                    .filter(x -> Objects.equals(x.getType(), QUALIFIER_PROPERTY_SOURCE_TYPE_SENSOR_ID))
                    .map(x -> x.getValue())
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException(
                            String.format("invalid path expression (expression: %s, reason: referred process property is not a sensor property)", expression)));
            return getSensorData(sensorID);
        }
        catch (ResourceNotFoundException e) {
            throw new IllegalArgumentException(
                    String.format("invalid path expression (expression: %s, reason: %s)",
                            expression,
                            e.getMessage()),
                    e);
        }
    }


    private Map<Instant, Double> evalSensorExpression(String expression, Map<String, String> matches) {
        return getSensorData(matches.get("sensor"));
    }


    private double evalMax(Map<Instant, Double> data, List<String> arguments) {
        if (Objects.nonNull(arguments) && !arguments.isEmpty()) {
            throw new IllegalArgumentException(String.format("MAX() does not accept any arguments but found %d (%s)",
                    arguments.size(),
                    String.join(", ", arguments)));
        }
        return data.values().stream().mapToDouble(Double::doubleValue).max().orElse(Double.NaN);
    }


    private double evalIntegral(Map<Instant, Double> data, List<String> arguments) {
        if (Objects.isNull(data) || data.isEmpty()) {
            return 0;
        }
        if (Objects.isNull(arguments) || arguments.size() != 1) {
            throw new IllegalArgumentException(
                    String.format(
                            "INTEGRAL() requires exactly one argument but found %d",
                            Objects.nonNull(arguments) ? arguments.size() : 0));
        }
        double result = 0;
        String timeUnit = arguments.get(0);
        List<Map.Entry<Instant, Double>> entries = new ArrayList<>(data.entrySet());
        entries.sort(Map.Entry.comparingByKey());
        for (int i = 0; i < entries.size(); i++) {
            Map.Entry<Instant, Double> current = entries.get(i);
            Instant intervalStart = i == 0
                    ? start.isBefore(current.getKey()) ? start : current.getKey()
                    : current.getKey();
            Instant intervalEnd = i == entries.size() - 1
                    ? end
                    : entries.get(i + 1).getKey();
            result += current.getValue() * intervalDuration(intervalStart, intervalEnd, timeUnit);
        }
        return result;
    }


    private static double intervalDuration(Instant start, Instant end, String timeUnit) {
        Duration duration = Duration.between(start, end);
        switch (timeUnit) {
            case "d":
                return duration.toMillis() / (1000.0 * 60 * 60 * 24);
            case "h":
                return duration.toMillis() / (1000.0 * 60 * 60);
            case "m":
                return duration.toMillis() / (1000.0 * 60);
            case "s":
                return duration.toMillis() / 1000.0;
            case "ms":
                return duration.toMillis();
            default:
                throw new IllegalArgumentException(String.format("Unsupported time unit (%s)", timeUnit));
        }
    }


    private Map<Instant, Double> getSensorData(String sensorID) {
        if (!sensorData.containsKey(sensorID)) {
            sensorData.put(sensorID, fetchSensorData(sensorID));
        }
        return sensorData.get(sensorID);
    }


    private Map<Instant, Double> fetchSensorData(String sensorID) {
        HttpClient client = HttpClient.newHttpClient();
        URI uri = URI.create(String.format("%s/measurements?sensor=%s&start=%s&end=%s",
                config.getDataCollectionAndObservationFrameworkRestEndpoint(),
                EncodingHelper.urlEncode(sensorID),
                EncodingHelper.urlEncode(DateTimeFormatter.ISO_INSTANT.format(start)),
                EncodingHelper.urlEncode(DateTimeFormatter.ISO_INSTANT.format(end))));
        HttpRequest request = HttpRequest.newBuilder()
                .uri(uri)
                .GET()
                .build();
        try {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200) {
                return mapper.readValue(response.body(), new TypeReference<Map<Instant, Double>>() {});
            }
            else {
                throw new RuntimeException(String.format("failed to read sensor data (sensorID: %s, status code: %d, response: %s)",
                        sensorID,
                        response.statusCode(),
                        response.body()));
            }
        }
        catch (Exception e) {
            throw new RuntimeException(
                    String.format("failed to read sensor data (sensorID: %s, reason: %s)",
                            sensorID,
                            e.getMessage()),
                    e);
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
}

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

import static eu.bi0space.dt.faaast.service.smt.process.Constants.FIELD_IDENTIFIABLE_ID;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import de.fraunhofer.iosb.ilt.faaast.service.ServiceContext;
import de.fraunhofer.iosb.ilt.faaast.service.assetconnection.AssetConnectionException;
import de.fraunhofer.iosb.ilt.faaast.service.config.CoreConfig;
import de.fraunhofer.iosb.ilt.faaast.service.dataformat.SerializationException;
import de.fraunhofer.iosb.ilt.faaast.service.exception.ConfigurationException;
import de.fraunhofer.iosb.ilt.faaast.service.exception.ConfigurationInitializationException;
import de.fraunhofer.iosb.ilt.faaast.service.exception.EndpointException;
import de.fraunhofer.iosb.ilt.faaast.service.model.api.modifier.QueryModifier;
import de.fraunhofer.iosb.ilt.faaast.service.model.api.paging.Page;
import de.fraunhofer.iosb.ilt.faaast.service.model.api.paging.PagingInfo;
import de.fraunhofer.iosb.ilt.faaast.service.util.EncodingHelper;
import de.fraunhofer.iosb.ilt.faaast.service.util.ReferenceBuilder;
import de.fraunhofer.iosb.ilt.faaast.service.util.ReferenceHelper;
import eu.bi0space.dt.faaast.service.smt.process.config.DCOFConfig;
import eu.bi0space.dt.faaast.service.smt.process.config.DigitalTaggingConfig;
import eu.bi0space.dt.faaast.service.smt.process.config.MFTConfig;
import eu.bi0space.dt.faaast.service.smt.process.config.ProcessSubmodelTemplateProcessorConfig;
import eu.bi0space.dt.faaast.service.smt.process.config.SCESConfig;
import eu.bi0space.dt.faaast.service.smt.process.fixture.aas.AasFixture;
import eu.bi0space.dt.faaast.service.smt.process.fixture.aas.BatchDT;
import eu.bi0space.dt.faaast.service.smt.process.fixture.aas.ProcessDT;
import eu.bi0space.dt.faaast.service.smt.process.fixture.faaast.ServiceContextFixture;
import eu.bi0space.dt.faaast.service.smt.process.fixture.faaast.persistence.PersistenceListener;
import eu.bi0space.dt.faaast.service.smt.process.fixture.server.http.service.DCOFHttpServerFixture;
import eu.bi0space.dt.faaast.service.smt.process.fixture.server.http.service.TimeSeriesElement;
import eu.bi0space.dt.faaast.service.smt.process.helper.ExpressionHelper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import javax.annotation.Nullable;
import org.eclipse.digitaltwin.aas4j.v3.model.AssetAdministrationShell;
import org.eclipse.digitaltwin.aas4j.v3.model.OperationVariable;
import org.eclipse.digitaltwin.aas4j.v3.model.Property;
import org.eclipse.digitaltwin.aas4j.v3.model.Referable;
import org.eclipse.digitaltwin.aas4j.v3.model.Reference;
import org.eclipse.digitaltwin.aas4j.v3.model.Submodel;
import org.eclipse.digitaltwin.aas4j.v3.model.SubmodelElement;
import org.eclipse.digitaltwin.aas4j.v3.model.SubmodelElementCollection;
import org.eclipse.digitaltwin.aas4j.v3.model.SubmodelElementList;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultSubmodel;
import org.junit.Ignore;
import org.junit.Rule;
import org.junit.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public class ProcessSubmodelTemplateProcessorTest {

    private static final Logger LOGGER = LoggerFactory.getLogger(ProcessSubmodelTemplateProcessorTest.class);

    private static final String SENSOR_ID = UUID.randomUUID().toString();
    private static final double SENSOR_MEASUREMENT = 42.0;
    private static final String TIME_SERIES_ID_SHORT = "TimeSeries";
    private static final String REPLACE_TARGET_ID_SHORT = "ToReplace";
    private static final String FIELD_ID_SHORT = "idShort";
    private static final String ADDITIONAL_SUBMODEL_ID = "changeme";
    private static final String ADDITIONAL_SUBMODEL_ID_EXPRESSION = "CONCAT('4', '2')";
    private static final String ADDITIONAL_SUBMODEL_EXPECTED_ID = "42";
    private static final int EXPECTED_REGISTERED_OPERATIONS = 2;
    private static final String DCOF_MQTT_ENDPOINT = "tcp://localhost:1883";
    private static final String DIGITAL_TAGGING_ENDPOINT = "http://localhost:5003";
    private static final String MATERIAL_FLOW_ENDPOINT = "http://localhost:5001";
    private static final String SCES_ENDPOINT = "http://localhost:5004";

    @Rule
    public final DCOFHttpServerFixture dcofHttp = new DCOFHttpServerFixture();

    /**
     * Verifies the complete templating mechanism: operation registration, the CreateBatchDT
     * operation and the evaluation of all template expressions.
     */
    @Test
    public void testTemplatingMechanismFull() throws Exception {
        Instant batchStart = Instant.now().minus(5, ChronoUnit.HOURS);
        Instant batchEnd = Instant.now().minus(1, ChronoUnit.HOURS);
        List<TestUnit> tests = templatingTestCases();
        stubSensorData(batchStart, batchEnd);

        BatchTemplate batchTemplate = buildBatchTemplate(tests);
        ProcessingEnvironment environment = ProcessingEnvironment.start(batchTemplate.content(), processorConfig(dcofHttp.uri("/")));

        assertTrue(environment.registerProcessSubmodel());
        // registers the operations declared in ProcessSubmodelTemplateProcessor#getOperationImplementations()
        verify(environment.serviceContext(), times(EXPECTED_REGISTERED_OPERATIONS)).getAssetConnectionManager();
        assertTrue(environment.hasOperationProvider(Constants.PROCESS_CREATE_BATCH_DT_ID_SHORT));

        OperationVariable[] operationResult = environment.invokeCreateBatch(
                UUID.randomUUID().toString(),
                batchStart,
                batchEnd,
                42.0,
                "potatoes");

        assertCreateBatchOperationResult(operationResult, batchTemplate.batchDTIdentifier());
        assertPersistedBatchEnvironment(environment);
        assertExpressionResults(environment.savedBatchDT(), tests);
        assertIdentifierExpression(environment.savedSubmodels());
    }


    @Ignore("TODO")
    @Test
    public void testOperationFailsUserInputRequired() {
        // TODO use a batch DT template with required user-provided properties, invoke the operation
        // and assert that it throws and reports the missing properties via the inoutput variables
    }


    @Test
    public void testFixture() throws Exception {
        String start = toIso(Instant.now().minus(4, ChronoUnit.HOURS));
        String end = toIso(Instant.now().plus(4, ChronoUnit.HOURS));
        List<TimeSeriesElement> measurements = List.of(new TimeSeriesElement(Instant.now(), SENSOR_MEASUREMENT));
        dcofHttp.doReturnSensorData(SENSOR_ID, start, end, measurements);

        try (HttpClient client = HttpClient.newHttpClient()) {
            assertMeasurementsResponse(client, start, end, measurements);
            assertHealthResponse(client);
        }
    }


    private void stubSensorData(Instant start, Instant end) throws JsonProcessingException {
        List<TimeSeriesElement> measurements = List.of(new TimeSeriesElement(Instant.now(), SENSOR_MEASUREMENT));
        dcofHttp.doReturnSensorData(SENSOR_ID, toIso(start), toIso(end), measurements);
    }


    private static List<TestUnit> templatingTestCases() {
        return List.of(
                TestUnit.property("41.0 + 1", "42.0", "value", ref -> ((Property) ref).getValue()),
                TestUnit.property("42.0", "42.0", "value", ref -> ((Property) ref).getValue()),
                TestUnit.property("false", "false", "value", ref -> ((Property) ref).getValue()),
                TestUnit.renamingProperty("'fourtytwo'", "fourtytwo"),
                TestUnit.renamingProperty("CONCAT('fourtytwo','-','hello')", "fourtytwo-hello"),
                TestUnit.submodelElementList(
                        ExpressionHelper.serviceCall(Constants.SERVICE_SENSOR_NAME, Map.of("id", SENSOR_ID)),
                        Double.toString(SENSOR_MEASUREMENT),
                        Constants.THIS,
                        ProcessSubmodelTemplateProcessorTest::lastTimeSeriesValue,
                        TIME_SERIES_ID_SHORT),

                // TODO how can i index a submodelElementList? "(reference: [ModelRef](SubmodelElement)0)" does not work.
                // TestUnit.property(ExpressionHelper.serviceCall(Constants.SERVICE_SENSOR_NAME, Map.of(), List.of("[0]")), "42", "idShort", Referable::getIdShort),

                // TODO wait for SCES support
                // TestUnit.property(ExpressionHelper.serviceCall(Constants.PROCESS_SCES_OPERATION_ID_SHORT, Map.of(), List.of("co2")), "42.0", "value",
                // x -> ((Property) x).getValue()),

                TestUnit.property(
                        ExpressionHelper.reference("this", List.of(Constants.BATCH_START_ID_SHORT)),
                        submodel -> submodel.getSubmodelElements().stream()
                                .filter(sme -> Objects.equals(sme.getIdShort(), REPLACE_TARGET_ID_SHORT))
                                .findFirst()
                                .orElseThrow(),
                        Constants.THIS,
                        x -> x,
                        REPLACE_TARGET_ID_SHORT));
    }


    private static Object lastTimeSeriesValue(Referable timeSeries) {
        var measurement = (SubmodelElementCollection) ((SubmodelElementList) timeSeries).getValue().getFirst();
        return ((Property) measurement.getValue().getLast()).getValue();
    }


    private static BatchTemplate buildBatchTemplate(List<TestUnit> tests) throws SerializationException {
        DefaultSubmodel.Builder batchDTTemplateBuilder = BatchDT.batchDTTemplateBuilder();
        tests.forEach(test -> batchDTTemplateBuilder.submodelElements(test.submodelElement()));
        Submodel batchDTTemplate = batchDTTemplateBuilder.build();
        return new BatchTemplate(
                batchDTTemplate.getId(),
                BatchDT.serialize(batchDTTemplate, submodelWithIdentifierExpression()));
    }


    private static Submodel submodelWithIdentifierExpression() {
        return BatchDT.attachQualifier(
                new DefaultSubmodel.Builder().id(ADDITIONAL_SUBMODEL_ID).build(),
                FIELD_IDENTIFIABLE_ID,
                ADDITIONAL_SUBMODEL_ID_EXPRESSION);
    }


    private static ProcessSubmodelTemplateProcessorConfig processorConfig(URI dcofEndpoint) {
        return ProcessSubmodelTemplateProcessorConfig.builder()
                .dataCollectionConfig(DCOFConfig.builder()
                        .restEndpoint(dcofEndpoint.toString())
                        .mqttEndpoint(DCOF_MQTT_ENDPOINT)
                        .build())
                .digitalTaggingConfig(DigitalTaggingConfig.builder().endpoint(DIGITAL_TAGGING_ENDPOINT).build())
                .materialFlowConfig(MFTConfig.builder().endpoint(MATERIAL_FLOW_ENDPOINT).build())
                .scesConfig(SCESConfig.builder().endpoint(SCES_ENDPOINT).build())
                .build();
    }


    private static void assertCreateBatchOperationResult(OperationVariable[] operationResult, String expectedBatchDTIdentifier) {
        assertEquals(1, operationResult.length);

        Property batchEndpoint = (Property) operationResult[0].getValue();
        assertEquals(Constants.PROCESS_CREATE_BATCH_DT_BATCH_ENDPOINT_ID_SHORT, batchEndpoint.getIdShort());
        assertEquals(expectedBatchDTIdentifier,
                EncodingHelper.base64UrlDecode(Arrays.stream(batchEndpoint.getValue().split("/")).toList().getLast()));
    }


    private static void assertPersistedBatchEnvironment(ProcessingEnvironment environment) {
        // one AAS for the batch DT environment and one for the process DT the batch DT is attached to
        assertEquals(2, environment.savedShells().size());
        assertEquals(2, environment.savedShells().getFirst().getSubmodels().size());
        assertEquals(2, environment.savedSubmodels().size());
    }


    private static void assertExpressionResults(Submodel batchDT, List<TestUnit> tests) {
        tests.forEach(test -> assertExpressionResult(batchDT, test));
    }


    private static void assertExpressionResult(Submodel batchDT, TestUnit test) {
        Object expectedResult = test.expectedResultAccessor().apply(batchDT);
        LOGGER.info("evaluating {}. should be: {}", test.expression(), expectedResult);
        assertEquals(expectedResult, batchDT.getSubmodelElements().stream()
                .filter(elem -> Objects.equals(elem.getIdShort(), test.resultIdShort()))
                .map(test.targetAccessor())
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException(String.format(
                        "No result present (idShort: %s, expression: %s, expectedResult: %s)",
                        test.resultIdShort(),
                        test.expression(),
                        expectedResult))));
    }


    private static void assertIdentifierExpression(List<Submodel> persistedSubmodels) {
        Submodel additionalSubmodel = persistedSubmodels.stream()
                .filter(submodel -> Objects.isNull(submodel.getSemanticId()))
                .findFirst()
                .orElseThrow();
        assertEquals(ADDITIONAL_SUBMODEL_EXPECTED_ID, additionalSubmodel.getId());
    }


    private void assertMeasurementsResponse(HttpClient client, String start, String end, List<TimeSeriesElement> measurements)
            throws IOException, InterruptedException {
        HttpResponse<String> response = client.send(
                HttpRequest.newBuilder(dcofHttp.uri(String.format("/measurements?sensor=%s&start=%s&end=%s",
                        EncodingHelper.urlEncode(SENSOR_ID), start, end)))
                        .GET()
                        .build(),
                HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
        assertEquals(new ObjectMapper().writeValueAsString(measurements), response.body());
    }


    private void assertHealthResponse(HttpClient client) throws IOException, InterruptedException {
        HttpResponse<String> response = client.send(
                HttpRequest.newBuilder(dcofHttp.uri("/health"))
                        .GET()
                        .build(),
                HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
        assertEquals("{\"status\":\"ok\"}", response.body());
    }


    private static String toIso(Instant instant) {
        return DateTimeFormatter.ISO_INSTANT.format(instant);
    }


    /**
     * The batch DT template under test together with the identifier of the batch DT submodel it contains.
     */
    private record BatchTemplate(String batchDTIdentifier, byte[] content) {}


    /**
     * A submodel element with an attached template expression together with the expectation for the
     * corresponding element in the instantiated batch DT.
     */
    record TestUnit(SubmodelElement submodelElement, String expression, Function<Submodel, Object> expectedResultAccessor, String targetField,
            Function<Referable, Object> targetAccessor,
            String resultIdShort) {

        /**
         * A property whose idShort is set by the expression, i.e. the element gets renamed when
         * instantiating the batch DT.
         */
        public static TestUnit renamingProperty(String expression, String resultIdShort) {
            return new TestUnit(
                    ExpressionHelper.expression(AasFixture.randomIdShort(), FIELD_ID_SHORT, expression),
                    expression,
                    submodel -> resultIdShort,
                    FIELD_ID_SHORT,
                    Referable::getIdShort,
                    resultIdShort);
        }


        public static TestUnit submodelElementList(String expression, Function<Submodel, Object> expectedResultAccessor, String targetField,
                                                   Function<Referable, Object> targetAccessor,
                                                   String idShort) {
            return new TestUnit(ExpressionHelper.expressionAsList(idShort, targetField, expression), expression, expectedResultAccessor, targetField, targetAccessor, idShort);
        }


        public static TestUnit submodelElementList(String expression, String expectedResult, String targetField,
                                                   Function<Referable, Object> targetAccessor,
                                                   String idShort) {
            return new TestUnit(ExpressionHelper.expressionAsList(idShort, targetField, expression), expression, submodel -> expectedResult, targetField, targetAccessor, idShort);
        }


        public static TestUnit property(String expression, String expectedResult, String targetField, Function<Referable, Object> targetAccessor) {
            return property(expression, (submodel -> expectedResult), targetField, targetAccessor, AasFixture.randomIdShort());
        }


        public static TestUnit property(String expression, Function<Submodel, Object> expectedResultAccessor, String targetField, Function<Referable, Object> targetAccessor) {
            return property(expression, expectedResultAccessor, targetField, targetAccessor, AasFixture.randomIdShort());
        }


        public static TestUnit property(String expression, Function<Submodel, Object> expectedResultAccessor, String targetField, Function<Referable, Object> targetAccessor,
                                        @Nullable String idShort) {
            return new TestUnit(ExpressionHelper.expression(idShort, targetField, expression), expression, expectedResultAccessor, targetField, targetAccessor, idShort);
        }

    }

    /**
     * Wires a {@link ProcessSubmodelTemplateProcessor} against a FA³ST {@link ServiceContext} and
     * records everything the processor persists.
     */
    private static final class ProcessingEnvironment {

        private final ProcessSubmodelTemplateProcessor processor;
        private final ServiceContext serviceContext;
        private final Submodel processSubmodel;
        private final CollectingPersistenceListener persistence;
        private boolean connectionsStarted;

        private ProcessingEnvironment(
                ProcessSubmodelTemplateProcessor processor,
                ServiceContext serviceContext,
                Submodel processSubmodel,
                CollectingPersistenceListener persistence) {
            this.processor = processor;
            this.serviceContext = serviceContext;
            this.processSubmodel = processSubmodel;
            this.persistence = persistence;
        }


        static ProcessingEnvironment start(byte[] batchTemplate, ProcessSubmodelTemplateProcessorConfig config)
                throws ConfigurationException, EndpointException, ConfigurationInitializationException {
            Submodel processSubmodel = ProcessDT.processDT(batchTemplate, new byte[0]);
            CollectingPersistenceListener persistence = new CollectingPersistenceListener(processSubmodel, BatchDT.holderFor(processSubmodel));
            ServiceContext serviceContext = ServiceContextFixture.get(persistence);

            ProcessSubmodelTemplateProcessor processor = new ProcessSubmodelTemplateProcessor();
            processor.init(CoreConfig.DEFAULT, config, serviceContext);

            return new ProcessingEnvironment(processor, serviceContext, processSubmodel, persistence);
        }


        ServiceContext serviceContext() {
            return serviceContext;
        }


        boolean registerProcessSubmodel() {
            boolean accepted = processor.accept(processSubmodel);
            if (accepted) {
                processor.add(processSubmodel);
            }
            return accepted;
        }


        boolean hasOperationProvider(String operationIdShort) {
            return serviceContext.getAssetConnectionManager().hasOperationProvider(operationReference(operationIdShort));
        }


        OperationVariable[] invokeCreateBatch(String batchId, Instant start, Instant end, double outputAmount, String outputUnit)
                throws AssetConnectionException {
            return invoke(
                    Constants.PROCESS_CREATE_BATCH_DT_ID_SHORT,
                    BatchDT.createBatchInputs(batchId, start, end, outputAmount, outputUnit),
                    BatchDT.createBatchInoutputs());
        }


        OperationVariable[] invoke(String operationIdShort, OperationVariable[] inputs, OperationVariable[] inoutputs) throws AssetConnectionException {
            startAssetConnections();
            var operationResult = serviceContext.getAssetConnectionManager().invoke(operationReference(operationIdShort), inputs, inoutputs);
            assertTrue(operationResult.isPresent());
            return operationResult.get();
        }


        List<AssetAdministrationShell> savedShells() {
            return persistence.savedShells;
        }


        List<Submodel> savedSubmodels() {
            return persistence.savedSubmodels;
        }


        Submodel savedBatchDT() {
            return persistence.savedSubmodels.stream()
                    .filter(submodel -> ReferenceHelper.equals(submodel.getSemanticId(), Constants.SMT_BATCH_SEMANTIC_ID))
                    .findFirst()
                    .orElseThrow(() -> new NoSuchElementException("no instantiated batch DT was persisted"));
        }


        private Reference operationReference(String operationIdShort) {
            return new ReferenceBuilder()
                    .submodel(processSubmodel)
                    .element(Constants.PROCESS_SERVICES_ID_SHORT)
                    .element(operationIdShort)
                    .build();
        }


        private void startAssetConnections() throws AssetConnectionException {
            if (!connectionsStarted) {
                serviceContext.getAssetConnectionManager().start();
                connectionsStarted = true;
            }
        }
    }

    /**
     * Serves a single process DT and records all shells and submodels the processor persists.
     */
    private static final class CollectingPersistenceListener implements PersistenceListener {

        private final Submodel processSubmodel;
        private final AssetAdministrationShell processShell;
        private final List<AssetAdministrationShell> savedShells = new ArrayList<>();
        private final List<Submodel> savedSubmodels = new ArrayList<>();

        private CollectingPersistenceListener(Submodel processSubmodel, AssetAdministrationShell processShell) {
            this.processSubmodel = processSubmodel;
            this.processShell = processShell;
        }


        @Override
        public Submodel getSubmodel(String id, QueryModifier modifier) {
            return processSubmodel;
        }


        @Override
        public Page<AssetAdministrationShell> getAllAssetAdministrationShells(QueryModifier modifier, PagingInfo paging) {
            return Page.of(processShell);
        }


        @Override
        public void save(AssetAdministrationShell shell) {
            savedShells.add(shell);
        }


        @Override
        public void save(Submodel submodel) {
            savedSubmodels.add(submodel);
        }
    }
}

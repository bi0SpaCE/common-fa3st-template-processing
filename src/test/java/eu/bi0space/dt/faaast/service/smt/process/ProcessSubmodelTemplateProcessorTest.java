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

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import de.fraunhofer.iosb.ilt.faaast.service.Service;
import de.fraunhofer.iosb.ilt.faaast.service.assetconnection.AssetConnectionException;
import de.fraunhofer.iosb.ilt.faaast.service.config.CoreConfig;
import de.fraunhofer.iosb.ilt.faaast.service.config.ServiceConfig;
import de.fraunhofer.iosb.ilt.faaast.service.dataformat.SerializationException;
import de.fraunhofer.iosb.ilt.faaast.service.endpoint.http.HttpEndpointConfig;
import de.fraunhofer.iosb.ilt.faaast.service.exception.ConfigurationException;
import de.fraunhofer.iosb.ilt.faaast.service.exception.EndpointException;
import de.fraunhofer.iosb.ilt.faaast.service.filestorage.memory.FileStorageInMemoryConfig;
import de.fraunhofer.iosb.ilt.faaast.service.messagebus.internal.MessageBusInternalConfig;
import de.fraunhofer.iosb.ilt.faaast.service.model.api.modifier.QueryModifier;
import de.fraunhofer.iosb.ilt.faaast.service.model.api.paging.Page;
import de.fraunhofer.iosb.ilt.faaast.service.model.api.paging.PagingInfo;
import de.fraunhofer.iosb.ilt.faaast.service.model.exception.PersistenceException;
import de.fraunhofer.iosb.ilt.faaast.service.persistence.memory.PersistenceInMemoryConfig;
import de.fraunhofer.iosb.ilt.faaast.service.util.EncodingHelper;
import de.fraunhofer.iosb.ilt.faaast.service.util.ReferenceBuilder;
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
import eu.bi0space.dt.faaast.service.smt.process.helper.ExpressionHelper;
import org.eclipse.digitaltwin.aas4j.v3.model.AssetAdministrationShell;
import org.eclipse.digitaltwin.aas4j.v3.model.Property;
import org.eclipse.digitaltwin.aas4j.v3.model.Referable;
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
import java.util.concurrent.CountDownLatch;
import java.util.function.Consumer;
import java.util.function.Function;
import javax.annotation.Nullable;

import static eu.bi0space.dt.faaast.service.smt.process.Constants.FIELD_IDENTIFIABLE_ID;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;


public class ProcessSubmodelTemplateProcessorTest {
    private static final Logger LOGGER = LoggerFactory.getLogger(ProcessSubmodelTemplateProcessorTest.class);

    @Rule
    public final DCOFHttpServerFixture dcofHttp = new DCOFHttpServerFixture();

    @Test
    public void testTemplatingMechanismFull()
            throws SerializationException, ConfigurationException, PersistenceException, AssetConnectionException, EndpointException, InterruptedException,
            JsonProcessingException {
        Instant batchStart = Instant.now().minus(5, ChronoUnit.HOURS);
        Instant batchEnd = Instant.now().minus(1, ChronoUnit.HOURS);
        String sensorId = "yolo123";
        Instant measurementTime = Instant.now();
        double measurement = 42.0;
        List<TimeSeriesElement> result = List.of(new TimeSeriesElement(measurementTime, measurement));
        dcofHttp.doReturnSensorData(sensorId, toIso(batchStart), toIso(batchEnd), result);

        DefaultSubmodel.Builder batchDTBuilder = BatchDT.batchDTTemplateBuilder();
        String batchDTIdentifier = batchDTBuilder.build().getId();
        List<TestUnit> tests = List.of(
                TestUnit.property("42.0", "42.0", "value", ref -> ((Property) ref).getValue()),
                TestUnit.property("false", "false", "value", ref -> ((Property) ref).getValue()),
                TestUnit.property("'fourtytwo'", "fourtytwo", "idShort", Referable::getIdShort),
                TestUnit.submodelElementList(ExpressionHelper.serviceCall(Constants.SERVICE_SENSOR_NAME, Map.of("id", sensorId)), "42.0",
                        Constants.THIS, x -> ((Property) ((SubmodelElementCollection) ((SubmodelElementList) x).getValue().getFirst()).getValue().getLast()).getValue(),
                        "TimeSeries"),

                // TODO how can i index a submodelElementList? "(reference: [ModelRef](SubmodelElement)0)" does not work.
                // TestUnit.property(ExpressionHelper.serviceCall(Constants.SERVICE_SENSOR_NAME, Map.of(), List.of("[0]")), "42", "idShort", Referable::getIdShort),

                // TODO wait for SCES support
                // TestUnit.property(ExpressionHelper.serviceCall(Constants.PROCESS_SCES_OPERATION_ID_SHORT, Map.of(), List.of("co2")), "42.0", "value",
                // x -> ((Property) x).getValue()),

                TestUnit.property(ExpressionHelper.reference("this", List.of(Constants.BATCH_START_ID_SHORT)),
                        sm -> sm.getSubmodelElements().stream().filter(sme -> Objects.equals(sme.getIdShort(), "ToReplace")).findFirst().get(),
                        Constants.THIS, x -> x, "ToReplace"));

        List<Consumer<Submodel>> consumers = tests.stream().map(test -> expressionAsserter(batchDTBuilder, test)).toList();

        Submodel additionalSubmodel = BatchDT.attachQualifier(new DefaultSubmodel.Builder().id("changeme").build(), FIELD_IDENTIFIABLE_ID, "CONCAT('4', '2')");
        byte[] template = BatchDT.serialize(batchDTBuilder.build(), additionalSubmodel);
        Submodel processDT = ProcessDT.processDT(template, new byte[0]);
        AssetAdministrationShell processShell = BatchDT.holderFor(processDT);

        final List<AssetAdministrationShell> resultShells = new ArrayList<>();
        final List<Submodel> resultSubmodels = new ArrayList<>();

        var serviceContextMock = ServiceContextFixture.get(new PersistenceListener() {
            @Override
            public Submodel getSubmodel(String id, QueryModifier modifier) {
                return processDT;
            }

            @Override
            public Page<AssetAdministrationShell> getAllAssetAdministrationShells(QueryModifier modifier, PagingInfo paging) {
                return Page.of(processShell);
            }

            @Override
            public void save(AssetAdministrationShell shell) {
                resultShells.add(shell);
            }

            @Override
            public void save(Submodel submodel) {
                resultSubmodels.add(submodel);
            }
        });

        var processor = new ProcessSubmodelTemplateProcessor();
        processor.init(
                CoreConfig.DEFAULT,
                ProcessSubmodelTemplateProcessorConfig.builder()
                        .dataCollectionConfig(DCOFConfig.builder().restEndpoint(dcofHttp.uri("/").toString()).mqttEndpoint("tcp://localhost:1883").build())
                        .digitalTaggingConfig(DigitalTaggingConfig.builder().endpoint("http://localhost:5003").build())
                        .materialFlowConfig(MFTConfig.builder().endpoint("http://localhost:5001").build())
                        .scesConfig(SCESConfig.builder().endpoint("http://localhost:5004").build())
                        .build(),
                serviceContextMock);

        assertTrue(processor.accept(processDT));
        processor.add(processDT);
        // Registers two operations of ProcessSubmodelTemplateProcessor#getOperationImplementations()
        verify(serviceContextMock, times(2)).getAssetConnectionManager();

        var createBatchOperationReference = new ReferenceBuilder()
                .submodel(processDT)
                .element(Constants.PROCESS_SERVICES_ID_SHORT)
                .element(Constants.PROCESS_CREATE_BATCH_DT_ID_SHORT)
                .build();

        assertTrue(serviceContextMock.getAssetConnectionManager().hasOperationProvider(createBatchOperationReference));

        serviceContextMock.getAssetConnectionManager().start();

        var inputVariables = BatchDT.createBatchInputs(UUID.randomUUID().toString(), batchStart, batchEnd, 42.0, "potatoes");
        var inoutputVariables = BatchDT.createBatchInoutputs();

        var operationResult = serviceContextMock.getAssetConnectionManager().invoke(createBatchOperationReference, inputVariables, inoutputVariables);

        assertTrue(operationResult.isPresent());
        assertEquals(1, operationResult.get().length);

        Property batchEndpoint = (Property) operationResult.get()[0].getValue();
        // Check that created batch DT has correct ID
        assertEquals(batchDTIdentifier, EncodingHelper.base64UrlDecode(Arrays.stream(batchEndpoint.getValue().split("/")).toList().getLast()));
        assertEquals(Constants.PROCESS_CREATE_BATCH_DT_BATCH_ENDPOINT_ID_SHORT, batchEndpoint.getIdShort());

        assertEquals(2, resultShells.size());
        assertEquals(2, resultShells.getFirst().getSubmodels().size());

        assertEquals("42", resultSubmodels.stream().filter(submodel -> submodel.getSemanticId() == null).findFirst().orElseThrow().getId());

        for (var consumer: consumers) {
            consumer.accept(resultSubmodels.stream().filter(submodel -> submodel.getSemanticId() != null).findFirst().orElseThrow());
        }
    }

    @Ignore("TODO")
    @Test
    public void testOperationFailsUserInputRequired() {
        //TODO
    }

    @Test
    public void testFixture() throws Exception {
        String sensorId = "yolo123";
        String start = toIso(Instant.now().minus(4, ChronoUnit.HOURS));
        String end = toIso(Instant.now().plus(4, ChronoUnit.HOURS));
        Instant now = Instant.now();
        double expectedValue = 42.0;
        String nowString = DateTimeFormatter.ISO_INSTANT.format(now);

        List<TimeSeriesElement> result = List.of(new TimeSeriesElement(now, expectedValue));

        dcofHttp.doReturnSensorData(sensorId, start, end, result);

        try (HttpClient client = HttpClient.newHttpClient()) {
            HttpResponse<String> response = client.send(
                    HttpRequest.newBuilder(dcofHttp.uri(String.format("/measurements?sensor=%s&start=%s&end=%s",
                                    EncodingHelper.urlEncode(sensorId), start, end)))
                            .GET()
                            .build(),
                    HttpResponse.BodyHandlers.ofString());

            assertEquals(200, response.statusCode());
            assertEquals(new ObjectMapper().writeValueAsString(List.of(new TimeSeriesElement(nowString, expectedValue))), response.body());

            response = client.send(
                    HttpRequest.newBuilder(dcofHttp.uri("/health"))
                            .GET()
                            .build(),
                    HttpResponse.BodyHandlers.ofString());

            assertEquals(200, response.statusCode());
            assertEquals("{\"status\":\"ok\"}", response.body());
        }
    }

    @Ignore
    @Test
    public void startServiceForManualTesting() throws Exception {
        Service service = new Service(
                new ServiceConfig.Builder()
                        .core(new CoreConfig.Builder()
                                .requestHandlerThreadPoolSize(2)
                                .operationTimeout(-1)
                                .build())
                        .persistence(new PersistenceInMemoryConfig())
                        .fileStorage(new FileStorageInMemoryConfig())
                        .endpoint(HttpEndpointConfig.builder()
                                .hostname("http://localhost")
                                .port(8080)
                                .ssl(false)
                                .sni(false)
                                .build())
                        .messageBus(new MessageBusInternalConfig())
                        .submodelTemplateProcessor(ProcessSubmodelTemplateProcessorConfig.builder()
                                .dataCollectionConfig(DCOFConfig.builder().restEndpoint("http://localhost:5002").mqttEndpoint("tcp://localhost:1883").build())
                                .digitalTaggingConfig(DigitalTaggingConfig.builder().endpoint("http://localhost:5003").build())
                                .materialFlowConfig(MFTConfig.builder().endpoint("http://localhost:5001").build())
                                .scesConfig(SCESConfig.builder().endpoint("http://localhost:5004").build())
                                .build())
                        .build());
        service.start();

        new CountDownLatch(1).await();
    }

    private static String toIso(Instant instant) {
        return DateTimeFormatter.ISO_INSTANT.format(instant);
    }

    /*
     * adds a property with an attached expression to the parentBuilder. Returns a check which should be called after the
     * instantiation with the instantiated submodel.
     */
    private Consumer<Submodel> expressionAsserter(DefaultSubmodel.Builder parentBuilder, TestUnit testUnit) {
        parentBuilder.submodelElements(testUnit.submodelElement());

        return (sm -> {
            LOGGER.info("evaluating {}. should be: {}", testUnit.expression(), testUnit.expectedResultAccessor().apply(sm));
            assertEquals(testUnit.expectedResultAccessor().apply(sm), sm.getSubmodelElements().stream()
                    .filter(elem -> Objects.equals(elem.getIdShort(), testUnit.idShort()))
                    .map(testUnit.targetAccessor())
                    .findFirst()
                    .orElseThrow(() -> new NoSuchElementException(String.format("No result present (idShort: %s, expression: %s, expectedResult: %s)",
                            testUnit.submodelElement().getIdShort(),
                            testUnit.expression,
                            testUnit.expectedResultAccessor().apply(sm)))));
        });
    }

    record TestUnit(SubmodelElement submodelElement, String expression, Function<Submodel, Object> expectedResultAccessor, String targetField,
            Function<Referable, Object> targetAccessor,
            @Nullable String idShort) {

        public static TestUnit submodelElementList(String expression, Function<Submodel, Object> expectedResultAccessor, String targetField,
                                                   Function<Referable, Object> targetAccessor,
                                                   @Nullable String idShort) {
            return new TestUnit(ExpressionHelper.expressionAsList(idShort, targetField, expression), expression, expectedResultAccessor, targetField, targetAccessor, idShort);
        }

        public static TestUnit submodelElementList(String expression, String expectedResult, String targetField,
                                                   Function<Referable, Object> targetAccessor,
                                                   @Nullable String idShort) {
            return new TestUnit(ExpressionHelper.expressionAsList(idShort, targetField, expression), expression, sm -> expectedResult, targetField, targetAccessor, idShort);
        }

        public static TestUnit property(String expression, String expectedResult, String targetField, Function<Referable, Object> targetAccessor) {
            String idShort = AasFixture.randomIdShort();
            return property(expression, (sm -> expectedResult), targetField, targetAccessor, idShort);
        }

        public static TestUnit property(String expression, Function<Submodel, Object> expectedResultAccessor, String targetField, Function<Referable, Object> targetAccessor) {
            return property(expression, expectedResultAccessor, targetField, targetAccessor, AasFixture.randomIdShort());
        }

        public static TestUnit property(String expression, Function<Submodel, Object> expectedResultAccessor, String targetField, Function<Referable, Object> targetAccessor,
                                        @Nullable String idShort) {
            return new TestUnit(ExpressionHelper.expression(idShort, targetField, expression), expression, expectedResultAccessor, targetField, targetAccessor, idShort);
        }

    }


    public record TimeSeriesElement(String time, Double value) {
        public TimeSeriesElement(Instant time, Double value) {
            this(toIso(time), value);
        }
    }
}

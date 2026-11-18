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
import eu.bi0space.dt.faaast.service.smt.process.fixture.aas.BatchDT;
import eu.bi0space.dt.faaast.service.smt.process.fixture.aas.ProcessDT;
import eu.bi0space.dt.faaast.service.smt.process.fixture.faaast.ServiceContextFixture;
import eu.bi0space.dt.faaast.service.smt.process.fixture.faaast.persistence.PersistenceListener;
import eu.bi0space.dt.faaast.service.smt.process.fixture.server.http.service.DCOFHttpServerFixture;
import eu.bi0space.dt.faaast.service.smt.process.helper.ExpressionHelper;
import org.eclipse.digitaltwin.aas4j.v3.model.AssetAdministrationShell;
import org.eclipse.digitaltwin.aas4j.v3.model.OperationVariable;
import org.eclipse.digitaltwin.aas4j.v3.model.Submodel;
import org.eclipse.digitaltwin.aas4j.v3.model.SubmodelElement;
import org.junit.Ignore;
import org.junit.Rule;
import org.junit.Test;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;


public class ProcessSubmodelTemplateProcessorTest {

    @Rule
    public final DCOFHttpServerFixture dcofHttp = new DCOFHttpServerFixture();

    @Test
    public void testTemplatingMechanismFull()
            throws SerializationException, ConfigurationException, PersistenceException, AssetConnectionException, EndpointException, InterruptedException {
        List<SubmodelElement> calls = List.of(
                ExpressionHelper.serviceCall("valueExpression", "value", Constants.SERVICE_SENSOR_NAME, Map.of("id", "123"), List.of("data"), null),
                ExpressionHelper.serviceCall("idShortExpression", "idShort", Constants.SERVICE_SENSOR_NAME, Map.of(), List.of("data"), null),
                ExpressionHelper.serviceCall("$thisExpression", Constants.THIS, Constants.PROCESS_SCES_OPERATION_ID_SHORT, Map.of(), List.of("data"), null),
                ExpressionHelper.serviceCall("valueExpression", "value", Constants.PROCESS_SCES_OPERATION_ID_SHORT, Map.of(), List.of("co2"), null));

        byte[] batchDT = BatchDT.batchDTTemplate(calls.toArray(new SubmodelElement[] {}));
        Submodel processDT = ProcessDT.processDT(batchDT, new byte[0]);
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

        var inputVariables = BatchDT.createBatchInputs(
                UUID.randomUUID().toString(),
                Instant.now().minus(5, ChronoUnit.HOURS),
                Instant.now().minus(1, ChronoUnit.HOURS), 42.0,
                "potatoes");

        var result = serviceContextMock.getAssetConnectionManager().invoke(createBatchOperationReference, inputVariables, new OperationVariable[] {});

        assertEquals(2, resultShells.size());
        assertEquals(2, resultShells.getFirst().getSubmodels().size());

        assertNotEquals("changeme", resultSubmodels.stream().filter(submodel -> submodel.getSemanticId() == null).findFirst().orElseThrow().getId());

        //waitForever();
    }

    @Test
    public void testFixture() throws Exception {
        String sensorId = "yolo123";
        String start = DateTimeFormatter.ISO_INSTANT.format(Instant.now().minus(4, ChronoUnit.HOURS));
        String end = DateTimeFormatter.ISO_INSTANT.format(Instant.now().plus(4, ChronoUnit.HOURS));
        Instant now = Instant.now();
        double expectedValue = 42.0;
        String nowString = DateTimeFormatter.ISO_INSTANT.format(now);

        Map<Instant, Double> result = Map.of(now, expectedValue);

        dcofHttp.doReturnSensorData(sensorId, start, end, result);

        try (HttpClient client = HttpClient.newHttpClient()) {
            HttpResponse<String> response = client.send(
                    HttpRequest.newBuilder(dcofHttp.uri(String.format("/measurements?sensor=%s&start=%s&end=%s",
                                    EncodingHelper.urlEncode(sensorId), start, end)))
                            .GET()
                            .build(),
                    HttpResponse.BodyHandlers.ofString());

            assertEquals(200, response.statusCode());
            assertEquals(String.format("{\"%s\":%s}", nowString, expectedValue), response.body());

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

        waitForever();
    }

    private void waitForever() throws InterruptedException {
        new CountDownLatch(1).await();
    }
}

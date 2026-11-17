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
import de.fraunhofer.iosb.ilt.faaast.service.ServiceContext;
import de.fraunhofer.iosb.ilt.faaast.service.config.CoreConfig;
import de.fraunhofer.iosb.ilt.faaast.service.config.ServiceConfig;
import de.fraunhofer.iosb.ilt.faaast.service.dataformat.SerializationException;
import de.fraunhofer.iosb.ilt.faaast.service.endpoint.http.HttpEndpointConfig;
import de.fraunhofer.iosb.ilt.faaast.service.exception.ConfigurationInitializationException;
import de.fraunhofer.iosb.ilt.faaast.service.filestorage.memory.FileStorageInMemoryConfig;
import de.fraunhofer.iosb.ilt.faaast.service.messagebus.internal.MessageBusInternalConfig;
import de.fraunhofer.iosb.ilt.faaast.service.persistence.memory.PersistenceInMemoryConfig;
import de.fraunhofer.iosb.ilt.faaast.service.util.EncodingHelper;
import eu.bi0space.dt.faaast.service.smt.process.config.DCOFConfig;
import eu.bi0space.dt.faaast.service.smt.process.config.DigitalTaggingConfig;
import eu.bi0space.dt.faaast.service.smt.process.config.MFTConfig;
import eu.bi0space.dt.faaast.service.smt.process.config.ProcessSubmodelTemplateProcessorConfig;
import eu.bi0space.dt.faaast.service.smt.process.config.SCESConfig;
import eu.bi0space.dt.faaast.service.smt.process.fixture.aas.BatchDT;
import eu.bi0space.dt.faaast.service.smt.process.fixture.aas.ProcessDT;
import eu.bi0space.dt.faaast.service.smt.process.fixture.server.http.service.DCOFHttpServerFixture;
import org.eclipse.digitaltwin.aas4j.v3.model.Submodel;
import org.junit.Ignore;
import org.junit.Rule;
import org.junit.Test;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.concurrent.CountDownLatch;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;


public class ProcessSubmodelTemplateProcessorTest {

    @Rule
    public final DCOFHttpServerFixture dcofHttp = new DCOFHttpServerFixture();

    @Test
    public void testTemplatingMechanismFull() throws SerializationException, ConfigurationInitializationException {
        byte[] batchDT = BatchDT.batchDTTemplate();
        Submodel processDT = ProcessDT.processDT(batchDT, new byte[0]);

        var processor = new ProcessSubmodelTemplateProcessor();
        processor.init(
                // TODO this may bite in the future
                CoreConfig.DEFAULT,
                ProcessSubmodelTemplateProcessorConfig.builder()
                .dataCollectionConfig(DCOFConfig.builder().restEndpoint(dcofHttp.uri("/").toString()).mqttEndpoint("tcp://localhost:1883").build())
                .digitalTaggingConfig(DigitalTaggingConfig.builder().endpoint("http://localhost:5003").build())
                .materialFlowConfig(MFTConfig.builder().endpoint("http://localhost:5001").build())
                .scesConfig(SCESConfig.builder().endpoint("http://localhost:5004").build())
                .build(),
                // TODO this will definitely bite in the future.
                // TODO will have to set up a mock that can listen to getPersistence().save(...). There, the template is stored.
                mock(ServiceContext.class));

        assertTrue(processor.accept(processDT));

        processor.add(processDT);

        // TODO do some testing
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
        new CountDownLatch(1).await();
    }
}

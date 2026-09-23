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
import de.fraunhofer.iosb.ilt.faaast.service.config.CoreConfig;
import de.fraunhofer.iosb.ilt.faaast.service.config.ServiceConfig;
import de.fraunhofer.iosb.ilt.faaast.service.endpoint.http.HttpEndpointConfig;
import de.fraunhofer.iosb.ilt.faaast.service.filestorage.memory.FileStorageInMemoryConfig;
import de.fraunhofer.iosb.ilt.faaast.service.messagebus.internal.MessageBusInternalConfig;
import de.fraunhofer.iosb.ilt.faaast.service.persistence.memory.PersistenceInMemoryConfig;
import java.util.concurrent.CountDownLatch;
import org.junit.Ignore;
import org.junit.Test;


public class ProcessSubmodelTemplateProcessorTest {

    @Test
    @Ignore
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
                                .hostname("https://localhost")
                                .build())
                        .messageBus(new MessageBusInternalConfig())
                        .submodelTemplateProcessor(ProcessSubmodelTemplateProcessorConfig.builder()
                                .dataCollectionAndObservationFrameworkRestEndpoint("http://localhost:5002")
                                .dataCollectionAndObservationFrameworkMqttEndpoint("tcp://localhost:1883")
                                .taggingEndpoint("http://localhost:5003")
                                .tracingEndpoint("http://localhost:5001")
                                .build())
                        .build());
        service.start();
        new CountDownLatch(1).await();
    }
}

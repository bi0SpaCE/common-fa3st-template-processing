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
package eu.bi0space.dt.faaast.service.smt.process.v01;

import static eu.bi0space.dt.faaast.service.smt.process.v01.Constants.SEMANTIC_ID_BATCH_TEMPLATE;
import static eu.bi0space.dt.faaast.service.smt.process.v01.Constants.SEMANTIC_ID_OP_CREATE_BATCH_DT;

import com.fasterxml.jackson.databind.ObjectMapper;
import de.fraunhofer.iosb.ilt.faaast.service.ServiceContext;
import de.fraunhofer.iosb.ilt.faaast.service.assetconnection.lambda.provider.LambdaOperationProvider;
import de.fraunhofer.iosb.ilt.faaast.service.config.CoreConfig;
import de.fraunhofer.iosb.ilt.faaast.service.exception.ConfigurationInitializationException;
import de.fraunhofer.iosb.ilt.faaast.service.model.SemanticIdPath;
import de.fraunhofer.iosb.ilt.faaast.service.model.value.Datatype;
import de.fraunhofer.iosb.ilt.faaast.service.model.value.TypedValue;
import de.fraunhofer.iosb.ilt.faaast.service.submodeltemplate.SubmodelTemplateProcessor;
import de.fraunhofer.iosb.ilt.faaast.service.util.EncodingHelper;
import de.fraunhofer.iosb.ilt.faaast.service.util.ReferenceHelper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.eclipse.digitaltwin.aas4j.v3.model.Blob;
import org.eclipse.digitaltwin.aas4j.v3.model.Operation;
import org.eclipse.digitaltwin.aas4j.v3.model.OperationVariable;
import org.eclipse.digitaltwin.aas4j.v3.model.Reference;
import org.eclipse.digitaltwin.aas4j.v3.model.Submodel;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultOperationVariable;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


/**
 * Implementation of {@link de.fraunhofer.iosb.ilt.faaast.service.filestorage.FileStorage} for file system storage.
 */
public class ProcessSubmodelTemplateProcessor implements SubmodelTemplateProcessor<ProcessSubmodelTemplateProcessorConfig> {

    private static final Logger LOGGER = LoggerFactory.getLogger(SubmodelTemplateProcessor.class);

    private ProcessSubmodelTemplateProcessorConfig config;
    private ServiceContext serviceContext;
    private final Map<String, Submodel> submodels = new HashMap<>();

    @Override
    public boolean accept(Submodel submodel) {
        return Objects.nonNull(submodel) && ReferenceHelper.equals(submodel.getSemanticId(), Constants.SEMANTIC_ID_SMT_PROCESS);
    }


    @Override
    public void init(CoreConfig coreConfig, ProcessSubmodelTemplateProcessorConfig config, ServiceContext serviceContext) throws ConfigurationInitializationException {
        this.config = config;
        this.serviceContext = serviceContext;
    }


    @Override
    public boolean add(Submodel submodel) {
        submodels.put(submodel.getId(), submodel);
        serviceContext.getAssetConnectionManager().registerLambdaOperationProvider(
                getCreateBatchDTOperationReference(submodel),
                LambdaOperationProvider.builder()
                        .handle((input, inoutput) -> createBatchDTOperation(submodel.getId(), input, inoutput))
                        .build());
        // create asset connections
        return false;
    }


    @Override
    public boolean update(Submodel submodel) {
        submodels.put(submodel.getId(), submodel);
        return false;
    }


    @Override
    public boolean delete(Submodel submodel) {
        serviceContext.getAssetConnectionManager().unregisterLambdaOperationProvider(getCreateBatchDTOperationReference(submodel));
        submodels.remove(submodel.getId());
        throw new UnsupportedOperationException("Not supported yet."); // Generated from nbfs://nbhost/SystemFileSystem/Templates/Classes/Code/GeneratedMethodBody
    }


    @Override
    public ProcessSubmodelTemplateProcessorConfig asConfig() {
        return config;
    }


    private Reference getCreateBatchDTOperationReference(Submodel submodel) {
        SemanticIdPath.builder()
                .semanticId(SEMANTIC_ID_OP_CREATE_BATCH_DT)
                .build()
                .resolve(submodel, Operation.class);
        throw new IllegalArgumentException("invalid submodel - does not contain CreateBatchDT operation");
    }


    private OperationVariable[] createBatchDTOperation(String submodelId, OperationVariable[] input, OperationVariable[] inoutput) {
        Submodel submodel = submodels.get(submodelId);
        Blob batchTemplate = SemanticIdPath.builder()
                .semanticId(SEMANTIC_ID_BATCH_TEMPLATE)
                .build()
                .resolveUnique(submodel, Blob.class);
        // fetch batch template
        //   template may contain something like SUM(sensor1) + AVG(sensor2)
        // fetch sensor data
        // fill template
        //   find computed properties -> determine which sensors to read & services to execute (& again sensors needed), compute formula
        //   find user-provided properties - ask via CLI/MQTT?
        return new OperationVariable[] {
                new DefaultOperationVariable.Builder()
                        .value(new DefaultProperty.Builder()
                                .idShort(Constants.ID_SHORT_ARG_CREATE_BATCH_DT_OUT_BATCH_ID)
                                .value("batch-id")
                                .build())
                        .build()
        };
    }


    private Map<String, TimeSeries> getSensorData(List<String> sensorIDs, Instant start, Instant end) throws IOException, InterruptedException {
        HttpClient client = HttpClient.newHttpClient();
        Map<String, TimeSeries> result = new HashMap<>();
        for (String sensorID: sensorIDs) {
            URI uri = URI.create(String.format("%s/measurements?sensor=%s&start=%s&end=%s",
                    config.getDataCollectionAndObservationFrameworkEndpoint(),
                    EncodingHelper.urlEncode(sensorID),
                    EncodingHelper.urlEncode(DateTimeFormatter.ISO_INSTANT.format(start)),
                    EncodingHelper.urlEncode(DateTimeFormatter.ISO_INSTANT.format(start))));
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(uri)
                    .GET()
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200) {
                result.put(sensorID, new ObjectMapper().readValue(response.body(), TimeSeries.class));
            }
            else {
                throw new RuntimeException(String.format("failed to read sensor data (sensorID: %s, status code: %d, response: %s)",
                        sensorID,
                        response.statusCode(),
                        response.body()));
            }
        }
        return result;
    }

    private static class TimeSeries<T extends TypedValue> {
        List<T> values;

        Datatype getDataType() {
            return Objects.nonNull(values) && !values.isEmpty() ? values.get(0).getDataType() : null;
        }
    }

    private static class TimeSeriesPoint<T extends TypedValue> {
        Instant time;
        T value;
    }

}

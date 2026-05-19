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

import static eu.bi0space.dt.faaast.service.smt.process.Constants.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.google.common.net.MediaType;
import de.fraunhofer.iosb.ilt.faaast.service.ServiceContext;
import de.fraunhofer.iosb.ilt.faaast.service.assetconnection.http.util.HttpConstants;
import de.fraunhofer.iosb.ilt.faaast.service.assetconnection.lambda.provider.LambdaOperationProvider;
import de.fraunhofer.iosb.ilt.faaast.service.assetconnection.mqtt.MqttAssetConnectionConfig;
import de.fraunhofer.iosb.ilt.faaast.service.assetconnection.mqtt.provider.config.MqttSubscriptionProviderConfig;
import de.fraunhofer.iosb.ilt.faaast.service.config.CoreConfig;
import de.fraunhofer.iosb.ilt.faaast.service.dataformat.DeserializationException;
import de.fraunhofer.iosb.ilt.faaast.service.dataformat.EnvironmentSerializationManager;
import de.fraunhofer.iosb.ilt.faaast.service.endpoint.http.HttpEndpoint;
import de.fraunhofer.iosb.ilt.faaast.service.exception.ConfigurationInitializationException;
import de.fraunhofer.iosb.ilt.faaast.service.model.EnvironmentContext;
import de.fraunhofer.iosb.ilt.faaast.service.model.Interface;
import de.fraunhofer.iosb.ilt.faaast.service.model.SemanticIdPath;
import de.fraunhofer.iosb.ilt.faaast.service.model.TypedInMemoryFile;
import de.fraunhofer.iosb.ilt.faaast.service.model.api.modifier.QueryModifier;
import de.fraunhofer.iosb.ilt.faaast.service.model.api.paging.Page;
import de.fraunhofer.iosb.ilt.faaast.service.model.api.paging.PagingInfo;
import de.fraunhofer.iosb.ilt.faaast.service.model.exception.AmbiguousElementException;
import de.fraunhofer.iosb.ilt.faaast.service.model.exception.PersistenceException;
import de.fraunhofer.iosb.ilt.faaast.service.model.exception.ResourceNotFoundException;
import de.fraunhofer.iosb.ilt.faaast.service.model.serialization.DataFormat;
import de.fraunhofer.iosb.ilt.faaast.service.model.visitor.AssetAdministrationShellElementWalker;
import de.fraunhofer.iosb.ilt.faaast.service.model.visitor.DefaultAssetAdministrationShellElementVisitor;
import de.fraunhofer.iosb.ilt.faaast.service.submodeltemplate.SubmodelTemplateProcessor;
import de.fraunhofer.iosb.ilt.faaast.service.util.EnvironmentHelper;
import de.fraunhofer.iosb.ilt.faaast.service.util.LambdaExceptionHelper;
import de.fraunhofer.iosb.ilt.faaast.service.util.ReferenceBuilder;
import de.fraunhofer.iosb.ilt.faaast.service.util.ReferenceHelper;
import eu.bi0space.dt.faaast.service.smt.process.model.TracingData;
import eu.bi0space.dt.faaast.service.smt.process.util.FileExtensionHelper;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.eclipse.digitaltwin.aas4j.v3.model.AssetAdministrationShell;
import org.eclipse.digitaltwin.aas4j.v3.model.Blob;
import org.eclipse.digitaltwin.aas4j.v3.model.DataTypeDefXsd;
import org.eclipse.digitaltwin.aas4j.v3.model.File;
import org.eclipse.digitaltwin.aas4j.v3.model.KeyTypes;
import org.eclipse.digitaltwin.aas4j.v3.model.Operation;
import org.eclipse.digitaltwin.aas4j.v3.model.OperationVariable;
import org.eclipse.digitaltwin.aas4j.v3.model.Property;
import org.eclipse.digitaltwin.aas4j.v3.model.QualifierKind;
import org.eclipse.digitaltwin.aas4j.v3.model.Reference;
import org.eclipse.digitaltwin.aas4j.v3.model.Submodel;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultFile;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultOperationVariable;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


/**
 * Implementation of {@link de.fraunhofer.iosb.ilt.faaast.service.filestorage.FileStorage} for file system storage.
 */
public class ProcessSubmodelTemplateProcessor implements SubmodelTemplateProcessor<ProcessSubmodelTemplateProcessorConfig> {

    private static final Logger LOGGER = LoggerFactory.getLogger(SubmodelTemplateProcessor.class);

    private CoreConfig coreConfig;
    private ProcessSubmodelTemplateProcessorConfig config;
    private ServiceContext serviceContext;
    private final Map<String, Submodel> submodels = new HashMap<>();
    private Map<String, MqttAssetConnectionConfig> assetConnections = new HashMap<>();
    private final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    @Override
    public boolean accept(Submodel submodel) {
        return Objects.nonNull(submodel) && ReferenceHelper.equals(submodel.getSemanticId(), Constants.SMT_PROCESS_SEMANTIC_ID);
    }


    @Override
    public void init(CoreConfig coreConfig, ProcessSubmodelTemplateProcessorConfig config, ServiceContext serviceContext) throws ConfigurationInitializationException {
        this.coreConfig = coreConfig;
        this.config = config;
        this.serviceContext = serviceContext;
    }


    @Override
    public boolean add(Submodel submodel) {
        submodels.put(submodel.getId(), submodel);
        serviceContext.getAssetConnectionManager().registerLambdaOperationProvider(
                getCreateBatchOperationReference(submodel),
                LambdaOperationProvider.builder()
                        .handle((input, inoutput) -> createBatchOperation(submodel.getId(), input, inoutput))
                        .build());
        mockSCES(submodel);
        try {
            MqttAssetConnectionConfig assetConnectionConfig = MqttAssetConnectionConfig.builder()
                    .serverUri(config.getDataCollectionAndObservationFrameworkMqttEndpoint())
                    .subscriptionProviders(getAssetConnectionSubscriptions(submodel))
                    .build();
            MqttAssetConnectionConfig oldAssetConnectionConfig = assetConnections.get(submodel.getId());
            serviceContext.getAssetConnectionManager().updateConnections(
                    Objects.nonNull(oldAssetConnectionConfig) ? List.of(oldAssetConnectionConfig) : List.of(),
                    Objects.nonNull(assetConnectionConfig) ? List.of(assetConnectionConfig) : List.of());
            assetConnections.put(submodel.getId(), assetConnectionConfig);
        }
        catch (AmbiguousElementException e) {
            LOGGER.warn("Failed to create asset connection for process property (process: {}, reason: {})", submodel.getId(), e);
        }
        return false;
    }


    private void mockSCES(Submodel submodel) {
        serviceContext.getAssetConnectionManager().registerLambdaOperationProvider(
                new ReferenceBuilder()
                        .submodel(submodel)
                        .element(PROCESS_SERVICES_ID_SHORT, KeyTypes.SUBMODEL_ELEMENT_COLLECTION)
                        .element("SCES", KeyTypes.OPERATION)
                        .build(),
                LambdaOperationProvider.builder()
                        .handle((input, inoutput) -> {
                            double energyConsumption = Double.parseDouble(((Property) input[0].getValue()).getValue());
                            return new OperationVariable[] {
                                    new DefaultOperationVariable.Builder()
                                            .value(new DefaultProperty.Builder()
                                                    .idShort("CO2eq")
                                                    .value(Double.toString(energyConsumption * 0.5)) // random logic for testing
                                                    .build())
                                            .build()
                            };
                        })
                        .build());

    }


    @Override
    public boolean update(Submodel submodel) {
        submodels.put(submodel.getId(), submodel);
        // update asset connections
        return false;
    }


    @Override
    public boolean delete(Submodel submodel) {
        serviceContext.getAssetConnectionManager().unregisterLambdaOperationProvider(getCreateBatchOperationReference(submodel));
        submodels.remove(submodel.getId());
        // delete asset connections
        serviceContext.getAssetConnectionManager().updateConnections(List.of(assetConnections.get(submodel.getId())), null);
        return false;
    }


    @Override
    public ProcessSubmodelTemplateProcessorConfig asConfig() {
        return config;
    }


    private Reference getCreateBatchOperationReference(Submodel submodel) {
        return ReferenceBuilder.forSubmodel(
                submodel,
                SemanticIdPath.builder()
                        .semanticId(PROCESS_CREATE_BATCH_SEMANTIC_ID)
                        .build()
                        .resolveUnique(submodel, Operation.class));
    }


    private Property getInputProperty(OperationVariable[] input, String idShort, DataTypeDefXsd datatype) {
        return Stream.of(input)
                .map(OperationVariable::getValue)
                .filter(x -> Objects.equals(x.getIdShort(), idShort))
                .filter(Property.class::isInstance)
                .map(Property.class::cast)
                .filter(x -> Objects.equals(x.getValueType(), datatype))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(String.format(
                        "mandatory input parameter not found (idShort: %s, datatype: %s)",
                        idShort,
                        datatype)));
    }


    private static Instant parseDateTime(String dateTime) {
        try {
            OffsetDateTime odt = OffsetDateTime.parse(dateTime);
            return odt.toInstant();
        }
        catch (Exception e) {
            LocalDateTime ldt = LocalDateTime.parse(dateTime);
            return ldt.toInstant(ZoneOffset.UTC);
        }
    }


    private void fetchAndAddTag(Submodel batchSubmodel, String batchId) throws PersistenceException {
        File tagFile;
        try {
            tagFile = EnvironmentHelper.resolve(ReferenceBuilder.forSubmodel(batchSubmodel.getId(), BATCH_TAG_ID_SHORT), batchSubmodel, File.class);
        }
        catch (ResourceNotFoundException e) {
            tagFile = new DefaultFile.Builder()
                    .idShort(BATCH_TAG_ID_SHORT)
                    .semanticId(BATCH_TAG_SEMANTIC_ID)
                    .build();
            batchSubmodel.getSubmodelElements().add(tagFile);
        }
        TypedInMemoryFile tag = generateTag(batchId);
        tag.setPath("./tag" + FileExtensionHelper.determineFileExtensionForImage(tag));
        tagFile.setContentType(tag.getContentType());
        tagFile.setValue(tag.getPath());
        serviceContext.getFileStorage().save(tag);
    }


    private TracingData getMaterialFlowTracingData(String batchId) throws PersistenceException {
        try {
            URL url = new URI(String.format("%s/batch/%s", config.getTracingEndpoint(), batchId)).toURL();
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json");

            int responseCode = connection.getResponseCode();
            if (responseCode >= 200 && responseCode < 300) {
                return mapper.readValue(connection.getInputStream(), TracingData.class);
            }
            else {
                throw new RuntimeException(String.format(
                        "failed to generate tag (reason: %s)",
                        new BufferedReader(new InputStreamReader(connection.getInputStream()))
                                .lines().reduce("", (acc, line) -> acc + line)));
            }
        }
        catch (URISyntaxException | IOException e) {
            throw new RuntimeException(String.format("failed to generate tag (reason: %s)", e.getMessage()), e);
        }
    }


    private OperationVariable[] createBatchOperation(String processSubmodelId, OperationVariable[] input, OperationVariable[] inoutput) {
        if (Objects.isNull(input) || input.length == 0) {
            throw new IllegalArgumentException("missing input arguments (expected: 3, found: 0)");
        }
        String batchId = getInputProperty(input, PROCESS_CREATE_BATCH_BATCH_ID_ID_SHORT, DataTypeDefXsd.STRING).getValue();
        Instant start = parseDateTime(getInputProperty(input, PROCESS_CREATE_BATCH_START_ID_SHORT, DataTypeDefXsd.DATE_TIME).getValue());
        Instant end = parseDateTime(getInputProperty(input, PROCESS_CREATE_BATCH_END_ID_SHORT, DataTypeDefXsd.DATE_TIME).getValue());
        Double outputAmount = Double.valueOf(getInputProperty(input, PROCESS_CREATE_BATCH_OUTPUT_AMOUNT_ID_SHORT, DataTypeDefXsd.DOUBLE).getValue());
        String outputUnit = getInputProperty(input, PROCESS_CREATE_BATCH_OUTPUT_UNIT_ID_SHORT, DataTypeDefXsd.STRING).getValue();
        try {
            Submodel batchSubmodel = instantiateBatchTemplate(processSubmodelId, start, end);
            // fetch fixed data from other systems, generate tag, etc
            // start, end, batchNo, OutputUnit, OutputAmount
            fetchAndAddTag(batchSubmodel, batchId);
            EnvironmentHelper.resolve(ReferenceBuilder.forSubmodel(batchSubmodel.getId(), BATCH_START_ID_SHORT), batchSubmodel, Property.class)
                    .setValue(DateTimeFormatter.ISO_INSTANT.format(start));
            EnvironmentHelper.resolve(ReferenceBuilder.forSubmodel(batchSubmodel.getId(), BATCH_END_ID_SHORT), batchSubmodel, Property.class)
                    .setValue(DateTimeFormatter.ISO_INSTANT.format(end));
            EnvironmentHelper.resolve(ReferenceBuilder.forSubmodel(batchSubmodel.getId(), BATCH_OUTPUT_AMOUNT_ID_SHORT), batchSubmodel, Property.class)
                    .setValue(Double.toString(outputAmount));
            EnvironmentHelper.resolve(ReferenceBuilder.forSubmodel(batchSubmodel.getId(), BATCH_OUTPUT_UNIT_ID_SHORT), batchSubmodel, Property.class)
                    .setValue(outputUnit);
            // not sure how to include Material Flow Tracing
            TracingData materialFlowTracingData = getMaterialFlowTracingData(batchId);
            EnvironmentHelper.resolve(ReferenceBuilder.forSubmodel(batchSubmodel.getId(), BATCH_BATCH_NO_ID_SHORT), batchSubmodel, Property.class)
                    .setValue(materialFlowTracingData.batchNo());

            serviceContext.getPersistence().save(batchSubmodel);
            AssetAdministrationShell aas = findParent(processSubmodelId);
            aas.getSubmodels().add(ReferenceBuilder.forSubmodel(batchSubmodel));
            serviceContext.getPersistence().save(aas);
            return new OperationVariable[] {
                    new DefaultOperationVariable.Builder()
                            .value(new DefaultProperty.Builder()
                                    .idShort(PROCESS_CREATE_BATCH_BATCH_ENDPOINT_ID_SHORT)
                                    .value(getSubmodelEndpoint(batchSubmodel.getId()))
                                    .build())
                            .build()
            };
        }
        catch (AmbiguousElementException | DeserializationException | ResourceNotFoundException e) {
            throw new RuntimeException(String.format("Failed to create batch (processId: %s, reason: error instantiating batch template, details: %s",
                    processSubmodelId,
                    e.getMessage(),
                    e));
        }
        catch (PersistenceException e) {
            throw new RuntimeException(String.format("Failed to create batch (processId: %s, reason: unable to add new submodel to AAS, details: %s",
                    processSubmodelId,
                    e.getMessage(),
                    e));
        }
    }

    private static final String REGEX_SUBMODEL_ENDPOINT = String.format("^%s-[0-9]+\\.[0-9]+$", Interface.SUBMODEL.getName());

    private String getSubmodelEndpoint(String submodelId) {
        return serviceContext.getEndpoints().stream()
                .filter(HttpEndpoint.class::isInstance)
                .map(HttpEndpoint.class::cast)
                .findFirst()
                .orElseThrow(() -> new RuntimeException("No HTTP endpoint found"))
                .getSubmodelEndpointInformation(submodelId)
                .stream()
                .filter(x -> x.get_interface().matches(REGEX_SUBMODEL_ENDPOINT))
                .findFirst()
                .orElseThrow(() -> new RuntimeException(String.format("No endpoint information for interface %s found", Interface.SUBMODEL.getName())))
                .getProtocolInformation()
                .getHref();
    }


    private TypedInMemoryFile generateTag(String batchId) {
        try {
            URL url = new URI(String.format("%s/generate-tag", config.getTaggingEndpoint())).toURL();
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json");

            String payload = "{\"batchId\":\"" + batchId + "\"}";

            try (OutputStream os = connection.getOutputStream()) {
                os.write(payload.getBytes("UTF-8"));
            }

            int responseCode = connection.getResponseCode();
            InputStream is;
            if (responseCode >= 200 && responseCode < 300) {
                is = connection.getInputStream();
            }
            else {
                is = connection.getErrorStream();
                throw new RuntimeException(String.format(
                        "failed to generate tag (reason: %s)",
                        new BufferedReader(new InputStreamReader(is))
                                .lines().reduce("", (acc, line) -> acc + line)));
            }

            try (InputStream inputStream = is; ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[1024];
                int bytesRead;
                while ((bytesRead = inputStream.read(buffer)) != -1) {
                    baos.write(buffer, 0, bytesRead);
                }
                return new TypedInMemoryFile.Builder()
                        .contentType(connection.getHeaderField(HttpConstants.CONTENT_TYPE))
                        .content(baos.toByteArray())
                        .build();
            }
        }
        catch (URISyntaxException | IOException e) {
            throw new RuntimeException(String.format("failed to generate tag (reason: %s)", e.getMessage()), e);
        }
    }


    private AssetAdministrationShell findParent(String submodelId) throws PersistenceException {
        Reference submodelReference = ReferenceBuilder.forSubmodel(submodelId);
        String cursor = null;
        Page<AssetAdministrationShell> page;
        do {
            page = serviceContext.getPersistence().getAllAssetAdministrationShells(QueryModifier.MINIMAL, PagingInfo.of(cursor, 3));
            Optional<AssetAdministrationShell> parent = page.getContent().stream()
                    .filter(aas -> aas.getSubmodels().stream().anyMatch(ref -> ReferenceHelper.equals(ref, submodelReference)))
                    .findFirst();
            if (parent.isPresent()) {
                return parent.get();
            }
            cursor = page.getMetadata().getCursor();
        } while (Objects.nonNull(cursor));
        throw new IllegalArgumentException(String.format("No parent AAS found for submodel (submodelId: %s)", submodelId));
    }


    private Submodel instantiateBatchTemplate(String processSubmodelId, Instant start, Instant end) throws AmbiguousElementException, DeserializationException {
        Submodel processSubmodel = submodels.get(processSubmodelId);
        Blob batchTemplate = SemanticIdPath.builder()
                .semanticId(PROCESS_BATCH_TEMPLATE_SEMANTIC_ID)
                .build()
                .resolveUnique(processSubmodel, Blob.class);
        EnvironmentContext environmentContext = EnvironmentSerializationManager.deserializerFor(DataFormat.forContentType(MediaType.parse(batchTemplate.getContentType())))
                .read(new ByteArrayInputStream(batchTemplate.getValue()));
        // more sanity checks
        Submodel template = environmentContext.getEnvironment().getSubmodels().get(0);
        Map<Property, String> sensorProperties = findProperties(
                template,
                BATCH_PROPERTY_SEMANTIC_ID,
                QUALIFIER_PROPERTY_SOURCE_SEMANTIC_ID,
                QUALIFIER_PROPERTY_SOURCE_TYPE_SENSOR_ID);
        Map<Property, String> computedProperties = findProperties(
                template,
                BATCH_PROPERTY_SEMANTIC_ID,
                QUALIFIER_PROPERTY_SOURCE_SEMANTIC_ID,
                QUALIFIER_PROPERTY_SOURCE_TYPE_COMPUTED);
        Map<Property, String> userProvidedProperties = findProperties(
                template,
                BATCH_PROPERTY_SEMANTIC_ID,
                QUALIFIER_PROPERTY_SOURCE_SEMANTIC_ID,
                QUALIFIER_PROPERTY_SOURCE_TYPE_USER_PROVIDED);
        Map<String, Double> evaluatedComputedProperties = FormulaEvaluator.eval(serviceContext, config, processSubmodel, start, end, new HashSet<>(computedProperties.values()));
        for (var property: computedProperties.entrySet()) {
            property.getKey().setValue(Double.toString(evaluatedComputedProperties.get(property.getValue())));
        }
        template.setId(template.getId().replace(ID_PLACEHOLER, UUID.randomUUID().toString()));
        // how to handle user-provided properties - ask via CLI/MQTT?
        return template;
    }


    private Map<Reference, MqttSubscriptionProviderConfig> getAssetConnectionSubscriptions(Submodel submodel) throws AmbiguousElementException {
        return findProperties(submodel, PROCESS_PROPERTY_SEMANTIC_ID, QUALIFIER_PROPERTY_SOURCE_SEMANTIC_ID, QUALIFIER_PROPERTY_SOURCE_TYPE_SENSOR_ID)
                .entrySet().stream()
                .collect(Collectors.toMap(
                        LambdaExceptionHelper.rethrowFunction(x -> EnvironmentHelper.asReference(x.getKey(), submodel)),
                        x -> MqttSubscriptionProviderConfig.builder()
                                .format("JSON")
                                .topic("sensors/" + x.getValue())
                                .build()));
    }


    private Map<Property, String> findProperties(Submodel submodel, Reference semanticIdProperty, Reference semanticIdQualifier, String qualifierType)
            throws AmbiguousElementException {
        if (Objects.isNull(submodel) || Objects.isNull(submodel.getSubmodelElements())) {
            return Map.of();
        }
        Map<Property, String> result = new HashMap<>();
        AssetAdministrationShellElementWalker.builder()
                .visitor(new DefaultAssetAdministrationShellElementVisitor() {
                    @Override
                    public void visit(Property property) {
                        if (!ReferenceHelper.equals(property.getSemanticId(), semanticIdProperty)
                                || Objects.isNull(property.getQualifiers())) {
                            return;
                        }
                        property.getQualifiers().stream()
                                .filter(Objects::nonNull)
                                .filter(x -> x.getKind() == QualifierKind.VALUE_QUALIFIER)
                                .filter(x -> ReferenceHelper.equals(x.getSemanticId(), semanticIdQualifier))
                                .filter(x -> Objects.equals(x.getType(), qualifierType))
                                .map(x -> x.getValue())
                                .findFirst()
                                .ifPresent(x -> result.put(property, x));
                    }
                })
                .build()
                .walk(submodel);
        return result;
    }

}

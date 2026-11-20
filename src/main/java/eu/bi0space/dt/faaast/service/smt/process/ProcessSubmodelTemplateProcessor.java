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

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.google.common.net.MediaType;
import de.fraunhofer.iosb.ilt.faaast.service.ServiceContext;
import de.fraunhofer.iosb.ilt.faaast.service.assetconnection.AssetConnectionConfig;
import de.fraunhofer.iosb.ilt.faaast.service.assetconnection.http.HttpAssetConnectionConfig;
import de.fraunhofer.iosb.ilt.faaast.service.assetconnection.http.provider.config.AsyncOperationMode;
import de.fraunhofer.iosb.ilt.faaast.service.assetconnection.http.provider.config.HttpOperationProviderConfig;
import de.fraunhofer.iosb.ilt.faaast.service.assetconnection.http.util.HttpConstants;
import de.fraunhofer.iosb.ilt.faaast.service.config.CoreConfig;
import de.fraunhofer.iosb.ilt.faaast.service.dataformat.DeserializationException;
import de.fraunhofer.iosb.ilt.faaast.service.dataformat.EnvironmentSerializationManager;
import de.fraunhofer.iosb.ilt.faaast.service.endpoint.http.HttpEndpoint;
import de.fraunhofer.iosb.ilt.faaast.service.model.Interface;
import de.fraunhofer.iosb.ilt.faaast.service.model.SemanticIdPath;
import de.fraunhofer.iosb.ilt.faaast.service.model.TypedInMemoryFile;
import de.fraunhofer.iosb.ilt.faaast.service.model.api.modifier.QueryModifier;
import de.fraunhofer.iosb.ilt.faaast.service.model.api.paging.Page;
import de.fraunhofer.iosb.ilt.faaast.service.model.api.paging.PagingInfo;
import de.fraunhofer.iosb.ilt.faaast.service.model.exception.AmbiguousElementException;
import de.fraunhofer.iosb.ilt.faaast.service.model.exception.PersistenceException;
import de.fraunhofer.iosb.ilt.faaast.service.model.exception.ResourceNotFoundException;
import de.fraunhofer.iosb.ilt.faaast.service.model.http.HttpMethod;
import de.fraunhofer.iosb.ilt.faaast.service.model.serialization.DataFormat;
import de.fraunhofer.iosb.ilt.faaast.service.submodeltemplate.SubmodelTemplateProcessor;
import de.fraunhofer.iosb.ilt.faaast.service.util.EnvironmentHelper;
import de.fraunhofer.iosb.ilt.faaast.service.util.LambdaExceptionHelper;
import de.fraunhofer.iosb.ilt.faaast.service.util.ReferenceBuilder;
import de.fraunhofer.iosb.ilt.faaast.service.util.ReferenceHelper;
import de.fraunhofer.iosb.ilt.faaast.service.util.StringHelper;
import eu.bi0space.aas.templating.TemplatingEngine;
import eu.bi0space.aas.templating.context.EvaluationContextImpl;
import eu.bi0space.aas.templating.context.scope.TemplateContext;
import eu.bi0space.aas.templating.exception.EnvironmentCommunicationException;
import eu.bi0space.aas.templating.exception.MalformedTemplateExpressionException;
import eu.bi0space.aas.templating.parser.expression.value.Value;
import eu.bi0space.dt.faaast.service.smt.process.config.ProcessSubmodelTemplateProcessorConfig;
import eu.bi0space.dt.faaast.service.smt.process.exception.MissingUserInputException;
import eu.bi0space.dt.faaast.service.smt.process.exception.TemplateException;
import eu.bi0space.dt.faaast.service.smt.process.model.AssetConnectionOperationInfo;
import eu.bi0space.dt.faaast.service.smt.process.model.LambdaConnectionOperationInfo;
import eu.bi0space.dt.faaast.service.smt.process.model.OperationInfo;
import eu.bi0space.dt.faaast.service.smt.process.model.TracingData;
import eu.bi0space.dt.faaast.service.smt.process.util.AasEnumHelper;
import eu.bi0space.dt.faaast.service.smt.process.util.FileExtensionHelper;
import eu.bi0space.dt.faaast.service.smt.process.util.TemplateHelper;
import org.apache.commons.lang3.function.TriFunction;
import org.eclipse.digitaltwin.aas4j.v3.model.AssetAdministrationShell;
import org.eclipse.digitaltwin.aas4j.v3.model.Blob;
import org.eclipse.digitaltwin.aas4j.v3.model.DataTypeDefXsd;
import org.eclipse.digitaltwin.aas4j.v3.model.Environment;
import org.eclipse.digitaltwin.aas4j.v3.model.File;
import org.eclipse.digitaltwin.aas4j.v3.model.OperationVariable;
import org.eclipse.digitaltwin.aas4j.v3.model.Property;
import org.eclipse.digitaltwin.aas4j.v3.model.Qualifiable;
import org.eclipse.digitaltwin.aas4j.v3.model.Reference;
import org.eclipse.digitaltwin.aas4j.v3.model.Submodel;
import org.eclipse.digitaltwin.aas4j.v3.model.SubmodelElement;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultBlob;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultFile;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultOperationVariable;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.apache.commons.lang3.function.TriFunction;
import org.eclipse.digitaltwin.aas4j.v3.model.AbstractLangString;
import org.eclipse.digitaltwin.aas4j.v3.model.AssetAdministrationShell;
import org.eclipse.digitaltwin.aas4j.v3.model.Blob;
import org.eclipse.digitaltwin.aas4j.v3.model.DataTypeDefXsd;
import org.eclipse.digitaltwin.aas4j.v3.model.Environment;
import org.eclipse.digitaltwin.aas4j.v3.model.File;
import org.eclipse.digitaltwin.aas4j.v3.model.OperationVariable;
import org.eclipse.digitaltwin.aas4j.v3.model.Property;
import org.eclipse.digitaltwin.aas4j.v3.model.Qualifiable;
import org.eclipse.digitaltwin.aas4j.v3.model.Reference;
import org.eclipse.digitaltwin.aas4j.v3.model.Submodel;
import org.eclipse.digitaltwin.aas4j.v3.model.SubmodelElement;
import org.eclipse.digitaltwin.aas4j.v3.model.SubmodelElementCollection;
import org.eclipse.digitaltwin.aas4j.v3.model.SubmodelElementList;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultBlob;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultFile;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultOperationVariable;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultProperty;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultSubmodelElementCollection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;


import static eu.bi0space.dt.faaast.service.smt.process.Constants.BATCH_END_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.BATCH_OUTPUT_AMOUNT_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.BATCH_OUTPUT_UNIT_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.BATCH_START_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.BATCH_TAG_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.BATCH_TAG_SEMANTIC_ID;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.ID_PLACEHOLER;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.PROCESS_BATCH_DT_TEMPLATE_SEMANTIC_ID;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.PROCESS_CREATE_BATCH_DT_BATCH_ENDPOINT_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.PROCESS_CREATE_BATCH_DT_BATCH_ID_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.PROCESS_CREATE_BATCH_DT_END_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.PROCESS_CREATE_BATCH_DT_OUTPUT_AMOUNT_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.PROCESS_CREATE_BATCH_DT_OUTPUT_UNIT_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.PROCESS_CREATE_BATCH_DT_START_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.PROCESS_QR_BATCH_ID_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.PROCESS_QR_QR_CODE_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.SMT_BATCH_SEMANTIC_ID;


/**
 * Implementation of
 * {@link de.fraunhofer.iosb.ilt.faaast.service.filestorage.FileStorage} for
 * file system storage.
 */
public class ProcessSubmodelTemplateProcessor implements SubmodelTemplateProcessor<ProcessSubmodelTemplateProcessorConfig> {

    private static final Logger LOGGER = LoggerFactory.getLogger(SubmodelTemplateProcessor.class);
    private static final String REGEX_SUBMODEL_ENDPOINT = String.format("^%s-[0-9]+\\.[0-9]+$", Interface.SUBMODEL.getName());
    private final Map<String, TriFunction<Submodel, OperationVariable[], OperationVariable[], OperationVariable[]>> OPERATION_HANDLERS_LAMBDA = Map.of(
            Constants.PROCESS_CREATE_BATCH_DT_ID_SHORT, this::createBatchDTOperation,
            Constants.PROCESS_QR_ID_SHORT, this::createQrOperation);
    private final Map<String, Function<Reference, AssetConnectionConfig>> OPERATION_HANDLERS_ASSET = new HashMap<>();

    private ConnectionManager connectionManager;

    private CoreConfig coreConfig;
    private ProcessSubmodelTemplateProcessorConfig config;
    private ServiceContext serviceContext;
    private final Map<String, Submodel> submodels = new HashMap<>();
    private final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    @Override
    public boolean accept(Submodel submodel) {
        return Objects.nonNull(submodel) && ReferenceHelper.equals(submodel.getSemanticId(), Constants.SMT_PROCESS_SEMANTIC_ID);
    }


    @Override
    public void init(CoreConfig coreConfig, ProcessSubmodelTemplateProcessorConfig config, ServiceContext serviceContext) {
        this.coreConfig = coreConfig;
        this.config = config;
        this.serviceContext = serviceContext;
        this.connectionManager = new ConnectionManager(serviceContext, config.getDataCollectionConfig(), getOperationImplementations());
    }


    private Map<String, OperationInfo> getOperationImplementations() {
        return Map.of(
                Constants.PROCESS_CREATE_BATCH_DT_ID_SHORT, new LambdaConnectionOperationInfo(this::createBatchDTOperation),
                Constants.PROCESS_SCES_OPERATION_ID_SHORT, new AssetConnectionOperationInfo(this::scesConnection));
    }


    private AssetConnectionConfig scesConnection(Reference reference) {
        try {
            return HttpAssetConnectionConfig.builder()
                    .baseUrl(config.getScesConfig().endpoint())
                    //.header(ID_PLACEHOLER, ID_PLACEHOLER)
                    .operationProvider(
                            reference,
                            HttpOperationProviderConfig.builder()
                                    .method(HttpMethod.POST.name())
                                    .mode(AsyncOperationMode.ASYNC_AAS)
                                    .path("...") // TODO: config
                                    // TODO maybe in-/output parameter mapping required
                                    .build())
                    .build();
        }
        catch (MalformedURLException e) {
            throw new RuntimeException("failed to register SCES asset connection", e);
        }
    }


    @Override
    public boolean add(Submodel submodel) {
        submodels.put(submodel.getId(), submodel);
        connectionManager.syncOperations(submodel);
        connectionManager.syncPropertySubscriptions(submodel);
        return false;
    }


    //    private void mockSCES(Submodel submodel) {
    //        serviceContext.getAssetConnectionManager().registerLambdaOperationProvider(
    //                new ReferenceBuilder()
    //                        .submodel(submodel)
    //                        .element(PROCESS_SERVICES_ID_SHORT, KeyTypes.SUBMODEL_ELEMENT_COLLECTION)
    //                        .element("SCES", KeyTypes.OPERATION)
    //                        .build(),
    //                LambdaOperationProvider.builder()
    //                        .handle((input, inoutput) -> {
    //                            double energyConsumption = Double.parseDouble(((Property) input[0].getValue()).getValue());
    //                            return new OperationVariable[] {
    //                                    new DefaultOperationVariable.Builder()
    //                                            .value(new DefaultProperty.Builder()
    //                                                    .idShort("CO2eq")
    //                                                    .value(Double.toString(energyConsumption * 0.5)) // random logic for testing
    //                                                    .build())
    //                                            .build()
    //                            };
    //                        })
    //                        .build());
    //
    //    }
    @Override
    public boolean update(Submodel submodel) {
        submodels.put(submodel.getId(), submodel);
        connectionManager.syncPropertySubscriptions(submodel);
        connectionManager.syncOperations(submodel);
        return false;
    }


    @Override
    public boolean delete(Submodel submodel) {
        submodels.remove(submodel.getId());
        connectionManager.delete(submodel.getId());
        return false;
    }


    @Override
    public ProcessSubmodelTemplateProcessorConfig asConfig() {
        return config;
    }


    private Property getMandatoryProperty(String idShort, DataTypeDefXsd datatype, OperationVariable[] input) {
        return getMandatoryProperty(idShort, datatype, Stream.of(input).map(OperationVariable::getValue).toList());
    }


    private <T extends SubmodelElement> T getMandatoryElement(String idShort, OperationVariable[] input, Class<T> type) {
        return getMandatoryElement(idShort, Stream.of(input).map(OperationVariable::getValue).toList(), type);
    }


    private Property getMandatoryProperty(String idShort, DataTypeDefXsd datatype, List<? extends SubmodelElement> elements) {
        return getOptionalProperty(idShort, datatype, elements)
                .orElseThrow(() -> new IllegalArgumentException(String.format(
                        "mandatory property not found (idShort: %s, datatype: %s)",
                        idShort,
                        datatype)));
    }


    private <T extends SubmodelElement> T getMandatoryElement(String idShort, List<? extends SubmodelElement> elements, Class<T> type) {
        return getOptionalElement(idShort, elements, type)
                .orElseThrow(() -> new IllegalArgumentException(String.format(
                        "mandatory element not found (idShort: %s, type: %s)",
                        idShort,
                        type)));
    }


    private Optional<Property> getOptionalProperty(String idShort, DataTypeDefXsd datatype, List<? extends SubmodelElement> elements) {
        return elements.stream()
                .filter(x -> Objects.equals(x.getIdShort(), idShort))
                .filter(Property.class::isInstance)
                .map(Property.class::cast)
                // TODO proposal: if no datatype is specified, assume string
                .filter(x -> Objects.equals(x.getValueType(), datatype) || (DataTypeDefXsd.STRING == datatype && Objects.isNull(x.getValueType())))
                .findFirst();
    }


    private <T extends SubmodelElement> Optional<T> getOptionalElement(String idShort, List<? extends SubmodelElement> elements, Class<T> type) {
        return elements.stream()
                .filter(x -> Objects.equals(x.getIdShort(), idShort))
                .filter(type::isInstance)
                .map(type::cast)
                .findFirst();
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
            URL url = new URI(String.format("%s/batch/%s", config.getMaterialFlowConfig().endpoint(), batchId)).toURL();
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


    private OperationVariable[] createBatchDTOperation(Submodel process, OperationVariable[] input, OperationVariable[] inoutput) {
        if (Objects.isNull(input) || input.length == 0) {
            throw new IllegalArgumentException("missing input arguments (expected: 3, found: 0)");
        }
        String batchId = getMandatoryProperty(PROCESS_CREATE_BATCH_DT_BATCH_ID_ID_SHORT, DataTypeDefXsd.STRING, input).getValue();
        Instant start = parseDateTime(getMandatoryProperty(PROCESS_CREATE_BATCH_DT_START_ID_SHORT, DataTypeDefXsd.DATE_TIME, input).getValue());
        Instant end = parseDateTime(getMandatoryProperty(PROCESS_CREATE_BATCH_DT_END_ID_SHORT, DataTypeDefXsd.DATE_TIME, input).getValue());
        Double outputAmount = Double.valueOf(getMandatoryProperty(PROCESS_CREATE_BATCH_DT_OUTPUT_AMOUNT_ID_SHORT, DataTypeDefXsd.DOUBLE, input).getValue());
        String outputUnit = getMandatoryProperty(PROCESS_CREATE_BATCH_DT_OUTPUT_UNIT_ID_SHORT, DataTypeDefXsd.STRING, input).getValue();
        Map<Reference, String> userProvidedPropertyValues = userProvidedPropertiesFromAas(
                getMandatoryElement(PROCESS_CREATE_BATCH_DT_USER_PROVIDED_PROPERTIES_ID_SHORT, input, SubmodelElementList.class));
        SubmodelElementList parameterUserProvidedProperty = getMandatoryElement(PROCESS_CREATE_BATCH_DT_USER_PROVIDED_PROPERTIES_ID_SHORT, inoutput, SubmodelElementList.class);
        try {
            Environment template = instantiateBatchTemplate(process.getId(), start, end, outputAmount, outputUnit, userProvidedPropertyValues);
            save(template, serviceContext);
            Submodel batchSubmodel = template.getSubmodels().stream()
                    .filter(x -> ReferenceHelper.equals(x.getSemanticId(), SMT_BATCH_SEMANTIC_ID))
                    .findFirst()
                    .get();
            AssetAdministrationShell aas = findParent(process.getId());
            aas.getSubmodels().add(ReferenceBuilder.forSubmodel(batchSubmodel));
            serviceContext.getPersistence().save(aas);
            return new OperationVariable[] {
                    new DefaultOperationVariable.Builder()
                            .value(new DefaultProperty.Builder()
                                    .idShort(PROCESS_CREATE_BATCH_DT_BATCH_ENDPOINT_ID_SHORT)
                                    .value(getSubmodelEndpoint(batchSubmodel.getId()))
                                    .build())
                            .build()
            };
        }
        catch (MissingUserInputException e) {
            parameterUserProvidedProperty.setValue(userProvidedPropertiesAsAas(e.getUserProvidedProperties()));
            throw e;
        }
        catch (AmbiguousElementException | DeserializationException | ResourceNotFoundException e) {
            throw new RuntimeException(String.format("Failed to create batch (processId: %s, reason: error instantiating batch template,
                    process.getId()), e);
        }
        catch (PersistenceException e) {
            throw new RuntimeException(String.format("Failed to create batch (processId: %s, reason: unable to add new submodel to AAS",
                    process.getId()), e);
        }
    }


    private List<SubmodelElement> userProvidedPropertiesAsAas(Map<Reference, Property> userProvidedProperties) {
        return userProvidedProperties.entrySet().stream()
                .map(x -> {
                    String preferredName = getPreferredLanguageValue(x.getValue().getDisplayName());
                    String name = StringHelper.isBlank(preferredName) ? x.getValue().getIdShort() : preferredName;
                    return new DefaultSubmodelElementCollection.Builder()
                            .value(new DefaultProperty.Builder()
                                    .idShort(Constants.PROCESS_CREATE_BATCH_DT_USER_PROVIDED_PROPERTIES_REFERENCE_ID_SHORT)
                                    .value(ReferenceHelper.asString(x.getKey()))
                                    .valueType(DataTypeDefXsd.STRING)
                                    .build())
                            .value(new DefaultProperty.Builder()
                                    .idShort(Constants.PROCESS_CREATE_BATCH_DT_USER_PROVIDED_PROPERTIES_NAME_ID_SHORT)
                                    .value(name)
                                    .valueType(DataTypeDefXsd.STRING)
                                    .build())
                            .value(new DefaultProperty.Builder()
                                    .idShort(Constants.PROCESS_CREATE_BATCH_DT_USER_PROVIDED_PROPERTIES_DESCRIPTION_ID_SHORT)
                                    .value(getPreferredLanguageValue(x.getValue().getDescription()))
                                    .valueType(DataTypeDefXsd.STRING)
                                    .build())
                            .value(new DefaultProperty.Builder()
                                    .idShort(Constants.PROCESS_CREATE_BATCH_DT_USER_PROVIDED_PROPERTIES_DATATYPE_ID_SHORT)
                                    .value(AasEnumHelper.serializeEnumName(x.getValue().getValueType()))
                                    .valueType(DataTypeDefXsd.STRING)
                                    .build())
                            .value(new DefaultProperty.Builder()
                                    .idShort(Constants.PROCESS_CREATE_BATCH_DT_USER_PROVIDED_PROPERTIES_VALUE_ID_SHORT)
                                    .value(x.getValue().getValue())
                                    .valueType(DataTypeDefXsd.STRING)
                                    .build())
                            .build();

                }).collect(Collectors.toList());
    }


    private Map<Reference, String> userProvidedPropertiesFromAas(SubmodelElementList list) {
        if (Objects.isNull(list) || list.getValue().isEmpty()) {
            return Map.of();
        }
        return list.getValue().stream()
                .filter(Objects::nonNull)
                .map(x -> {
                    if (!SubmodelElementCollection.class.isInstance(x)) {
                        throw new IllegalArgumentException(String.format(
                                "unsupported format for user-provided property (expected: SubmodelElementCollection, actual: %s)",
                                x.getClass()));
                    }
                    SubmodelElementCollection collection = SubmodelElementCollection.class.cast(x);
                    Property reference = getMandatoryProperty(Constants.PROCESS_CREATE_BATCH_DT_USER_PROVIDED_PROPERTIES_REFERENCE_ID_SHORT, DataTypeDefXsd.STRING,
                            collection.getValue());
                    Property value = getMandatoryProperty(Constants.PROCESS_CREATE_BATCH_DT_USER_PROVIDED_PROPERTIES_VALUE_ID_SHORT, DataTypeDefXsd.STRING, collection.getValue());
                    return Map.entry(ReferenceHelper.parse(reference.getValue()), value.getValue());
                })
                .collect(Collectors.toMap(x -> x.getKey(), x -> x.getValue()));
    }


    private String getPreferredLanguageValue(List<? extends AbstractLangString> values) {
        if (Objects.isNull(values) || values.isEmpty()) {
            return "";
        }
        if (!StringHelper.isBlank(config.getPreferredLanguage())) {
            Optional<? extends AbstractLangString> value = values.stream()
                    .filter(x -> !StringHelper.isBlank(x.getText()))
                    .filter(x -> Objects.equals(x.getLanguage(), config.getPreferredLanguage()))
                    .findAny();
            if (value.isPresent()) {
                return value.get().getText();
            }
        }
        return values.getFirst().getText();

    }


    private void save(Environment environment, ServiceContext serviceContext) {
        try {
            environment.getAssetAdministrationShells().forEach(LambdaExceptionHelper.rethrowConsumer(serviceContext.getPersistence()::save));
            environment.getSubmodels().forEach(LambdaExceptionHelper.rethrowConsumer(serviceContext.getPersistence()::save));
            environment.getConceptDescriptions().forEach(LambdaExceptionHelper.rethrowConsumer(serviceContext.getPersistence()::save));
        }
        catch (Exception e) {
            //
        }
    }


    private OperationVariable[] createQrOperation(Submodel process, OperationVariable[] input, OperationVariable[] inoutput) {
        if (Objects.isNull(input) || input.length == 0) {
            throw new IllegalArgumentException("missing input arguments (expected: 1, found: 0)");
        }
        String batchId = getMandatoryProperty(PROCESS_QR_BATCH_ID_ID_SHORT, DataTypeDefXsd.STRING, input).getValue();
        TypedInMemoryFile tag = generateTag(batchId);
        return new OperationVariable[] {
                new DefaultOperationVariable.Builder()
                        .value(new DefaultBlob.Builder()
                                .idShort(PROCESS_QR_QR_CODE_ID_SHORT)
                                .contentType(tag.getContentType())
                                .value(tag.getContent())
                                .build())
                        .build()
        };
    }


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
            URL url = new URI(String.format("%s/generate-tag", config.getDigitalTaggingConfig().endpoint())).toURL();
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


    private Environment instantiateBatchTemplate(
                                                 String processSubmodelId,
                                                 Instant start,
                                                 Instant end,
                                                 double outputAmount,
                                                 String outputUnit,
                                                 Map<Reference, String> userProvidedPropertyValues)
            throws AmbiguousElementException, DeserializationException, ResourceNotFoundException {
        // get batch SM
        Submodel processSubmodel = submodels.get(processSubmodelId);
        Blob batchTemplate = SemanticIdPath.builder()
                // TODO kind-of-bug: if two blobs exist (e.g., batch/dpp template), and both have no idShort, one is selected at random
                //      nowhere along the SemanticIdPath - EnvironmentHelper - ReferenceHelper line is checked if idShort == null
                .semanticId(PROCESS_BATCH_DT_TEMPLATE_SEMANTIC_ID)
                .build()
                .resolveUnique(processSubmodel, Blob.class);
        Environment template = EnvironmentSerializationManager
                .deserializerFor(DataFormat.forContentType(MediaType.parse(batchTemplate.getContentType())))
                .read(new ByteArrayInputStream(batchTemplate.getValue()))
                .getEnvironment();
        // identify batch submodel
        List<Submodel> batchSubmodels = template.getSubmodels().stream()
                .filter(x -> ReferenceHelper.equals(x.getSemanticId(), SMT_BATCH_SEMANTIC_ID))
                .toList();
        if (batchSubmodels.size() != 1) {
            throw new TemplateException(String.format("batch DT template must contain exactly one submodel with semanticId '%s' (actual: %d)",
                    ReferenceHelper.asString(SMT_BATCH_SEMANTIC_ID),
                    batchSubmodels.size()));
        }
        Submodel batchSubmodel = batchSubmodels.getFirst();
        // set batch metadata
        EnvironmentHelper.resolve(ReferenceBuilder.forSubmodel(batchSubmodel.getId(), BATCH_START_ID_SHORT), batchSubmodel, Property.class)
                .setValue(DateTimeFormatter.ISO_INSTANT.format(start));
        EnvironmentHelper.resolve(ReferenceBuilder.forSubmodel(batchSubmodel.getId(), BATCH_END_ID_SHORT), batchSubmodel, Property.class)
                .setValue(DateTimeFormatter.ISO_INSTANT.format(end));
        EnvironmentHelper.resolve(ReferenceBuilder.forSubmodel(batchSubmodel.getId(), BATCH_OUTPUT_AMOUNT_ID_SHORT), batchSubmodel, Property.class)
                .setValue(Double.toString(outputAmount));
        EnvironmentHelper.resolve(ReferenceBuilder.forSubmodel(batchSubmodel.getId(), BATCH_OUTPUT_UNIT_ID_SHORT), batchSubmodel, Property.class)
                .setValue(outputUnit);
        // TODO batchSubmodel was null, is it allowed to just pass the batchSubmodel in this stage?
        return instantiateTemplate(processSubmodel, batchSubmodel, template, start, end);
    }

    private Environment instantiateTemplate(Submodel processSubmodel,
            Submodel batchSubmodel,
            Environment template,
            Instant batchStart,
            Instant batchEnd,
            Map<Reference, String> userProvidedPropertyValues)
            throws AmbiguousElementException, DeserializationException {
        if (Objects.isNull(template)
                || template.getSubmodels().isEmpty()
                || template.getAssetAdministrationShells().size() > 1) {
            throw new TemplateException("templates must contain at least 1 submodel and at most 1 AAS");
        }
        // find all user-provided properties
        //  request values for user-provided properties
        //  fill user-provided properties
        // find all expressions
        //  evaluate each
        //  update values
        // create new submodel
        // find user provided properties not present in process and batchDT
        // if needed, ask user for user-provided properties
        // register $sensor method
        // find all expressions & eval
        // only request missing user provided properites
        // if user input required, write required to inout variables and throw exception
        //   how to do this? introduce intarnal exception
        List<Property> definedUserProvidedProperties = TemplateHelper.findUserProvidedProperties(template);
        // find which ones are missing
        // if missing, throw
        Map<Reference, Property> resolvedActualUserProvidedProperties;
        try {
            resolvedActualUserProvidedProperties = EnvironmentHelper.resolve(userProvidedPropertyValues.keySet(), template, Property.class);
        } catch (ResourceNotFoundException e) {
            throw new TemplateException("user-provided property not found", e);
        }
        resolvedActualUserProvidedProperties.entrySet().stream()
                .forEach(provided -> {
                    if (definedUserProvidedProperties.stream().noneMatch(defined -> defined == provided.getValue())) {
                        throw new TemplateException(String.format(
                                "user-provided property not found (idShort: %s, value: %s)",
                                provided.getValue().getIdShort(),
                                provided.getValue().getValue()));
                    }
                    provided.getValue().setValue(userProvidedPropertyValues.get(provided.getKey()));
                });
        // check if any required parameter is not provided
        List<Property> missingRequiredUserProvidedProperties = definedUserProvidedProperties.stream()
                .filter(x -> StringHelper.isBlank(x.getValue()))
                .filter(defined -> resolvedActualUserProvidedProperties.values().stream().noneMatch(provided -> defined == provided))
                .toList();
        if (!missingRequiredUserProvidedProperties.isEmpty()) {
            throw new MissingUserInputException(resolvedActualUserProvidedProperties);
        }
        // replace ${id} in IDs
        resolveIdPlaceholder(template);

        // resolve Expressions
        EvaluationContextImpl evaluationContext = new EvaluationContextImpl(
                TemplateContext.builder()
                        .process(processSubmodel)
                        .batch(batchSubmodel)
                        .build(),
                serviceContext);
        evaluationContext.registerService(Constants.SERVICE_SENSOR_NAME, CachedSensorDataProvider.getNewCachedProvider(batchStart, batchEnd, config.getDataCollectionConfig()));
        TemplatingEngine templatingEngine = new TemplatingEngine(evaluationContext);
        Map<Qualifiable, Map<String, String>> expressions = TemplateHelper.findExpressionQualifiers(template);
        expressions.forEach((qualifiable, fields) ->
                fields.forEach((fieldName, expression) -> {
                    try {
                        Value value = templatingEngine.evaluate(expression);
                        if (Objects.equals(fieldName, Constants.THIS)) {
                            // replace whole object
                            if (Objects.isNull(value) || !value.isSubmodelElement()) {
                                throw new TemplateException(String.format("cannot replace object with %s", value));
                            }
                            SubmodelElement valueSubmodelElement = value.asSubmodelElement();

                            if (!qualifiable.getClass().isAssignableFrom(valueSubmodelElement.getClass())) {
                                throw new TemplateException(String.format(
                                        "cannot replace object of type '%s' with object of type '%s' because it is not a subtype",
                                        qualifiable.getClass(),
                                        valueSubmodelElement.getClass()
                                ));
                            }
                            if (qualifiable instanceof Submodel oldSubmodel && valueSubmodelElement instanceof Submodel newSubmodel) {
                                updateSubmodelId(template, oldSubmodel.getId(), newSubmodel.getId());
                            }
                            // TODO this will replace the idShort in any case. is this desired?
                            BeanUtils.copyProperties(valueSubmodelElement, qualifiable);
                        }
                        else {
                            TemplateHelper.setValue(qualifiable, fieldName, value.value(), template);
                            if (qualifiable instanceof Submodel submodel && Objects.equals(fieldName, Constants.FIELD_IDENTIFIABLE_ID)) {
                                updateSubmodelId(template, submodel.getId(), value.asString());
                            }
                        }
                    }
                    catch (MalformedTemplateExpressionException | EnvironmentCommunicationException e) {
                        throw new RuntimeException(String.format("failed to evaluate expression: %s", expression), e);
                    }
                }));
        return template;
    }


    private static void resolveIdPlaceholder(Environment environment) {
        environment.getAssetAdministrationShells().stream()
                .filter(x -> x.getId().contains(ID_PLACEHOLER))
                .forEach(x -> x.setId(x.getId().replace(ID_PLACEHOLER, generateRandomId())));
        environment.getConceptDescriptions().stream()
                .filter(x -> x.getId().contains(ID_PLACEHOLER))
                .forEach(x -> x.setId(x.getId().replace(ID_PLACEHOLER, generateRandomId())));
        environment.getSubmodels().stream()
                .filter(x -> x.getId().contains(ID_PLACEHOLER))
                .forEach(x -> {
                    String oldId = x.getId();
                    String newId = x.getId().replace(ID_PLACEHOLER, generateRandomId());
                    x.setId(newId);
                    updateSubmodelId(environment, oldId, newId);
                });
    }


    private static String generateRandomId() {
        return UUID.randomUUID().toString();
    }


    private static void updateSubmodelId(Environment environment, String oldSubmodelId, String newSubmodelId) {
        // TODO should all appearances be replaced, e.g., in semanticId?
        environment.getAssetAdministrationShells().stream()
                .forEach(aas -> {
                    Reference oldSubmodelRef = ReferenceBuilder.forSubmodel(oldSubmodelId);
                    Reference newSubmodelRef = ReferenceBuilder.forSubmodel(newSubmodelId);
                    Reference temp = ReferenceHelper.findSameReference(aas.getSubmodels(), oldSubmodelRef);
                    if (Objects.nonNull(temp)) {
                        aas.getSubmodels().remove(temp);
                        aas.getSubmodels().add(newSubmodelRef);
                    }
                });
    }

}

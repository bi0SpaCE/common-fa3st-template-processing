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
import de.fraunhofer.iosb.ilt.faaast.service.ServiceContext;
import de.fraunhofer.iosb.ilt.faaast.service.assetconnection.http.HttpAssetConnectionConfig;
import de.fraunhofer.iosb.ilt.faaast.service.assetconnection.http.provider.config.AsyncOperationMode;
import de.fraunhofer.iosb.ilt.faaast.service.assetconnection.http.provider.config.HttpOperationProviderConfig;
import de.fraunhofer.iosb.ilt.faaast.service.assetconnection.http.util.HttpConstants;
import de.fraunhofer.iosb.ilt.faaast.service.config.CoreConfig;
import de.fraunhofer.iosb.ilt.faaast.service.dataformat.DeserializationException;
import de.fraunhofer.iosb.ilt.faaast.service.endpoint.http.HttpEndpoint;
import de.fraunhofer.iosb.ilt.faaast.service.model.Interface;
import de.fraunhofer.iosb.ilt.faaast.service.model.TypedInMemoryFile;
import de.fraunhofer.iosb.ilt.faaast.service.model.api.modifier.QueryModifier;
import de.fraunhofer.iosb.ilt.faaast.service.model.api.paging.Page;
import de.fraunhofer.iosb.ilt.faaast.service.model.api.paging.PagingInfo;
import de.fraunhofer.iosb.ilt.faaast.service.model.exception.AmbiguousElementException;
import de.fraunhofer.iosb.ilt.faaast.service.model.exception.PersistenceException;
import de.fraunhofer.iosb.ilt.faaast.service.model.exception.ResourceNotFoundException;
import de.fraunhofer.iosb.ilt.faaast.service.model.http.HttpMethod;
import de.fraunhofer.iosb.ilt.faaast.service.model.visitor.ReferenceCollector;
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
import eu.bi0space.aas.templating.model.expression.value.Value;
import eu.bi0space.dt.faaast.service.smt.process.config.QualifiedSubmodelTemplateProcessorConfig;
import eu.bi0space.dt.faaast.service.smt.process.exception.MissingUserInputException;
import eu.bi0space.dt.faaast.service.smt.process.exception.TemplateException;
import eu.bi0space.dt.faaast.service.smt.process.model.AssetConnectionOperationInfo;
import eu.bi0space.dt.faaast.service.smt.process.model.OperationInfo;
import eu.bi0space.dt.faaast.service.smt.process.model.TracingData;
import eu.bi0space.dt.faaast.service.smt.process.util.AasEnumHelper;
import eu.bi0space.dt.faaast.service.smt.process.util.FileExtensionHelper;
import eu.bi0space.dt.faaast.service.smt.process.util.TemplateHelper;
import org.eclipse.digitaltwin.aas4j.v3.model.AbstractLangString;
import org.eclipse.digitaltwin.aas4j.v3.model.AssetAdministrationShell;
import org.eclipse.digitaltwin.aas4j.v3.model.DataTypeDefXsd;
import org.eclipse.digitaltwin.aas4j.v3.model.Environment;
import org.eclipse.digitaltwin.aas4j.v3.model.File;
import org.eclipse.digitaltwin.aas4j.v3.model.OperationVariable;
import org.eclipse.digitaltwin.aas4j.v3.model.Property;
import org.eclipse.digitaltwin.aas4j.v3.model.Qualifiable;
import org.eclipse.digitaltwin.aas4j.v3.model.Referable;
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

import java.io.BufferedReader;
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
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static eu.bi0space.dt.faaast.service.smt.process.Constants.BATCH_TAG_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.BATCH_TAG_SEMANTIC_ID;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.ID_PLACEHOLER;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.PROCESS_QR_BATCH_ID_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.PROCESS_QR_QR_CODE_ID_SHORT;


/**
 * Implementation of
 * {@link de.fraunhofer.iosb.ilt.faaast.service.filestorage.FileStorage} for
 * file system storage.
 */
public abstract class QualifiedSubmodelTemplateProcessor implements SubmodelTemplateProcessor<QualifiedSubmodelTemplateProcessorConfig> {

    protected ServiceContext serviceContext;
    protected final Map<String, Submodel> submodels = new HashMap<>();

    private static final Logger LOGGER = LoggerFactory.getLogger(QualifiedSubmodelTemplateProcessor.class);
    private static final String REGEX_SUBMODEL_ENDPOINT = String.format("^%s-[0-9]+\\.[0-9]+$", Interface.SUBMODEL.getName());

    private final ConnectionManager connectionManager = new ConnectionManager(getAllOperations());

    private QualifiedSubmodelTemplateProcessorConfig config;
    private final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    @Override
    public void init(CoreConfig coreConfig, QualifiedSubmodelTemplateProcessorConfig config, ServiceContext serviceContext) {
        this.config = config;
        this.serviceContext = serviceContext;
        this.connectionManager.init(serviceContext, config.getDataCollectionConfig());
    }

    @Override
    public boolean add(Submodel submodel) {
        submodels.put(submodel.getId(), submodel);
        connectionManager.syncOperations(submodel);
        connectionManager.syncPropertySubscriptions(submodel);
        return false;
    }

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
    public QualifiedSubmodelTemplateProcessorConfig asConfig() {
        return config;
    }

    protected Map<String, OperationInfo> getAllOperations() {
        Map<String, OperationInfo> operations = new HashMap<>(defaultOperationImplementations());
        operations.putAll(getOperationImplementations());
        return operations;
    }

    protected abstract Map<String, OperationInfo> getOperationImplementations();

    protected HttpAssetConnectionConfig scesConnection(Reference reference) {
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

    private Map<String, OperationInfo> defaultOperationImplementations() {
        return Map.of(Constants.PROCESS_SCES_OPERATION_ID_SHORT, new AssetConnectionOperationInfo(this::scesConnection));
    }

    protected Property getMandatoryProperty(String idShort, DataTypeDefXsd datatype, OperationVariable[] input) {
        return getMandatoryProperty(idShort, datatype, Stream.of(input).map(OperationVariable::getValue).toList());
    }

    protected <T extends SubmodelElement> T getMandatoryElement(String idShort, OperationVariable[] input, Class<T> type) {
        return getMandatoryElement(idShort, Stream.of(input).map(OperationVariable::getValue).toList(), type);
    }

    protected Property getMandatoryProperty(String idShort, DataTypeDefXsd datatype, List<? extends SubmodelElement> elements) {
        return getOptionalProperty(idShort, datatype, elements)
                .orElseThrow(() -> new IllegalArgumentException(String.format(
                        "mandatory property not found (idShort: %s, datatype: %s)",
                        idShort,
                        datatype)));
    }

    protected <T extends SubmodelElement> T getMandatoryElement(String idShort, List<? extends SubmodelElement> elements, Class<T> type) {
        return getOptionalElement(idShort, elements, type)
                .orElseThrow(() -> new IllegalArgumentException(String.format(
                        "mandatory element not found (idShort: %s, type: %s)",
                        idShort,
                        type)));
    }

    protected Optional<Property> getOptionalProperty(String idShort, DataTypeDefXsd datatype, List<? extends SubmodelElement> elements) {
        return elements.stream()
                .filter(x -> Objects.equals(x.getIdShort(), idShort))
                .filter(Property.class::isInstance)
                .map(Property.class::cast)
                // TODO proposal: if no datatype is specified, assume string
                .filter(x -> Objects.equals(x.getValueType(), datatype) || (DataTypeDefXsd.STRING == datatype && Objects.isNull(x.getValueType())))
                .findFirst();
    }

    protected <T extends SubmodelElement> Optional<T> getOptionalElement(String idShort, List<? extends SubmodelElement> elements, Class<T> type) {
        for (SubmodelElement x: elements) {
            if (Objects.equals(x.getIdShort(), idShort)) {
                if (type.isInstance(x)) {
                    T obj = type.cast(x);
                    return Optional.of(obj);
                }
            }
        }
        return Optional.empty();
    }

    protected static Instant parseDateTime(String dateTime) {
        try {
            OffsetDateTime odt = OffsetDateTime.parse(dateTime);
            return odt.toInstant();
        }
        catch (Exception e) {
            LocalDateTime ldt = LocalDateTime.parse(dateTime);
            return ldt.toInstant(ZoneOffset.UTC);
        }
    }

    protected void fetchAndAddTag(Submodel batchSubmodel, String batchId) throws PersistenceException {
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

    protected TracingData getMaterialFlowTracingData(String batchId) throws PersistenceException {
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

    protected List<SubmodelElement> userProvidedPropertiesAsAas(Map<Reference, Property> userProvidedProperties) {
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

    protected Map<Reference, String> userProvidedPropertiesFromAas(SubmodelElementList list) {
        if (Objects.isNull(list) || list.getValue().isEmpty()) {
            return Map.of();
        }
        return list.getValue().stream()
                .filter(Objects::nonNull)
                .map(x -> {
                    if (!(x instanceof SubmodelElementCollection collection)) {
                        throw new IllegalArgumentException(String.format(
                                "unsupported format for user-provided property (expected: SubmodelElementCollection, actual: %s)",
                                x.getClass()));
                    }
                    Property reference = getMandatoryProperty(Constants.PROCESS_CREATE_BATCH_DT_USER_PROVIDED_PROPERTIES_REFERENCE_ID_SHORT, DataTypeDefXsd.STRING,
                            collection.getValue());
                    Property value = getMandatoryProperty(Constants.PROCESS_CREATE_BATCH_DT_USER_PROVIDED_PROPERTIES_VALUE_ID_SHORT, DataTypeDefXsd.STRING, collection.getValue());
                    return Map.entry(ReferenceHelper.parse(reference.getValue()), value.getValue());
                })
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    protected static Map<Reference, Property> toReferences(List<Property> properties, Environment template) {
        return properties.stream()
                .collect(Collectors.toMap(
                        x -> findReference(x, template),
                        x -> x));
    }

    protected static Reference findReference(Property property, Environment template) {
        return template.getSubmodels().stream()
                .flatMap(submodel -> ReferenceCollector.collect(submodel).entrySet().stream())
                .filter(x -> x.getValue() == property)
                .map(Map.Entry::getKey)
                .findFirst()
                .orElseThrow(() -> new TemplateException(String.format(
                        "failed to determine reference for user-provided property (idShort: %s)",
                        property.getIdShort())));
    }

    protected String getPreferredLanguageValue(List<? extends AbstractLangString> values) {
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

    protected void save(Environment environment) {
        try {
            environment.getAssetAdministrationShells().forEach(LambdaExceptionHelper.rethrowConsumer(serviceContext.getPersistence()::save));
            environment.getSubmodels().forEach(LambdaExceptionHelper.rethrowConsumer(serviceContext.getPersistence()::save));
            environment.getConceptDescriptions().forEach(LambdaExceptionHelper.rethrowConsumer(serviceContext.getPersistence()::save));
        }
        catch (PersistenceException e) {
            //
        }
    }

    protected void save(AssetAdministrationShell shell) {
        try {
            serviceContext.getPersistence().save(shell);
        }
        catch (PersistenceException e) {
            //
        }
    }

    protected OperationVariable[] createQrOperation(Submodel process, OperationVariable[] input, OperationVariable[] inoutput) {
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

    protected String getSubmodelEndpoint(String submodelId) {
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

    protected TypedInMemoryFile generateTag(String batchId) {
        try {
            URL url = new URI(String.format("%s/generate-tag", config.getDigitalTaggingConfig().endpoint())).toURL();
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json");

            String payload = "{\"batchId\":\"" + batchId + "\"}";

            try (OutputStream os = connection.getOutputStream()) {
                os.write(payload.getBytes(StandardCharsets.UTF_8));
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

    protected AssetAdministrationShell findParent(String submodelId) throws PersistenceException {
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

    protected Environment instantiateTemplate(Submodel processSubmodel,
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
        }
        catch (ResourceNotFoundException e) {
            throw new TemplateException("user-provided property not found", e);
        }
        resolvedActualUserProvidedProperties.forEach((reference, property) -> {
            if (definedUserProvidedProperties.stream().noneMatch(defined -> defined == property)) {
                throw new TemplateException(String.format(
                        "user-provided property not found (idShort: %s, value: %s)",
                        property.getIdShort(),
                        property.getValue()));
            }
            property.setValue(userProvidedPropertyValues.get(reference));
        });
        // check if any required parameter is not provided
        List<Property> missingRequiredUserProvidedProperties = definedUserProvidedProperties.stream()
                .filter(x -> StringHelper.isBlank(x.getValue()))
                .filter(defined -> resolvedActualUserProvidedProperties.values().stream().noneMatch(provided -> defined == provided))
                .toList();
        if (!missingRequiredUserProvidedProperties.isEmpty()) {
            throw new MissingUserInputException(toReferences(missingRequiredUserProvidedProperties, template));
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
                            // TODO this will NOT replace the idShort in any case. is this desired?
                            String idShortOld = qualifiable instanceof Referable r ? r.getIdShort() : null;
                            BeanUtils.copyProperties(valueSubmodelElement, qualifiable);
                            if (idShortOld != null) {
                                ((Referable) qualifiable).setIdShort(idShortOld);
                            }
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

    protected static void resolveIdPlaceholder(Environment environment) {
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

    protected static String generateRandomId() {
        return UUID.randomUUID().toString();
    }

    protected static void updateSubmodelId(Environment environment, String oldSubmodelId, String newSubmodelId) {
        // TODO should all appearances be replaced, e.g., in semanticId?
        environment.getAssetAdministrationShells()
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

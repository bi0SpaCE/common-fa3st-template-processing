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

import static eu.bi0space.dt.faaast.service.smt.process.Constants.BATCH_END_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.BATCH_OUTPUT_AMOUNT_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.BATCH_OUTPUT_UNIT_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.BATCH_START_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.PROCESS_BATCH_DT_TEMPLATE_SEMANTIC_ID;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.PROCESS_CREATE_BATCH_DT_BATCH_ENDPOINT_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.PROCESS_CREATE_BATCH_DT_BATCH_ID_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.PROCESS_CREATE_BATCH_DT_END_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.PROCESS_CREATE_BATCH_DT_OUTPUT_AMOUNT_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.PROCESS_CREATE_BATCH_DT_OUTPUT_UNIT_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.PROCESS_CREATE_BATCH_DT_START_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.PROCESS_CREATE_BATCH_DT_USER_PROVIDED_PROPERTIES_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.SMT_BATCH_SEMANTIC_ID;

import com.google.common.net.MediaType;
import de.fraunhofer.iosb.ilt.faaast.service.dataformat.DeserializationException;
import de.fraunhofer.iosb.ilt.faaast.service.dataformat.EnvironmentSerializationManager;
import de.fraunhofer.iosb.ilt.faaast.service.model.SemanticIdPath;
import de.fraunhofer.iosb.ilt.faaast.service.model.exception.AmbiguousElementException;
import de.fraunhofer.iosb.ilt.faaast.service.model.exception.PersistenceException;
import de.fraunhofer.iosb.ilt.faaast.service.model.exception.ResourceNotFoundException;
import de.fraunhofer.iosb.ilt.faaast.service.model.serialization.DataFormat;
import de.fraunhofer.iosb.ilt.faaast.service.util.EnvironmentHelper;
import de.fraunhofer.iosb.ilt.faaast.service.util.ReferenceBuilder;
import de.fraunhofer.iosb.ilt.faaast.service.util.ReferenceHelper;
import eu.bi0space.aas.templating.context.EvaluationContextImpl;
import eu.bi0space.aas.templating.context.scope.TemplateContext;
import eu.bi0space.dt.faaast.service.smt.process.exception.MissingUserInputException;
import eu.bi0space.dt.faaast.service.smt.process.exception.TemplateException;
import eu.bi0space.dt.faaast.service.smt.process.model.LambdaConnectionOperationInfo;
import eu.bi0space.dt.faaast.service.smt.process.model.OperationInfo;
import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.eclipse.digitaltwin.aas4j.v3.model.AssetAdministrationShell;
import org.eclipse.digitaltwin.aas4j.v3.model.Blob;
import org.eclipse.digitaltwin.aas4j.v3.model.DataTypeDefXsd;
import org.eclipse.digitaltwin.aas4j.v3.model.Environment;
import org.eclipse.digitaltwin.aas4j.v3.model.OperationVariable;
import org.eclipse.digitaltwin.aas4j.v3.model.Property;
import org.eclipse.digitaltwin.aas4j.v3.model.Reference;
import org.eclipse.digitaltwin.aas4j.v3.model.Submodel;
import org.eclipse.digitaltwin.aas4j.v3.model.SubmodelElementList;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultOperationVariable;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultProperty;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultSubmodelElementList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


/**
 * Implementation of {@link QualifiedSubmodelTemplateProcessor} for process submodel templates.
 */
public class ProcessSubmodelTemplateProcessor extends QualifiedSubmodelTemplateProcessor {

    private static final Logger LOGGER = LoggerFactory.getLogger(ProcessSubmodelTemplateProcessor.class);

    @Override
    public boolean accept(Submodel submodel) {
        return Objects.nonNull(submodel) && ReferenceHelper.equals(submodel.getSemanticId(), Constants.SMT_PROCESS_SEMANTIC_ID);
    }


    @Override
    protected Map<String, OperationInfo> getOperationImplementations() {
        return Map.of(
                Constants.PROCESS_CREATE_BATCH_DT_ID_SHORT, new LambdaConnectionOperationInfo(this::createBatchDTOperation));
    }


    private OperationVariable[] createBatchDTOperation(Submodel process, OperationVariable[] input, OperationVariable[] inoutput) {
        if (Objects.isNull(input) || input.length == 0) {
            throw new IllegalArgumentException("missing input arguments (expected: 3, found: 0)");
        }
        String batchId = getMandatoryProperty(PROCESS_CREATE_BATCH_DT_BATCH_ID_ID_SHORT, DataTypeDefXsd.STRING, input).getValue();
        Instant start = parseDateTime(getMandatoryProperty(PROCESS_CREATE_BATCH_DT_START_ID_SHORT, DataTypeDefXsd.DATE_TIME, input).getValue());
        Instant end = parseDateTime(getMandatoryProperty(PROCESS_CREATE_BATCH_DT_END_ID_SHORT, DataTypeDefXsd.DATE_TIME, input).getValue());
        double outputAmount = Double.parseDouble(getMandatoryProperty(PROCESS_CREATE_BATCH_DT_OUTPUT_AMOUNT_ID_SHORT, DataTypeDefXsd.DOUBLE, input).getValue());
        String outputUnit = getMandatoryProperty(PROCESS_CREATE_BATCH_DT_OUTPUT_UNIT_ID_SHORT, DataTypeDefXsd.STRING, input).getValue();
        Map<Reference, String> userProvidedPropertyValues = userProvidedPropertiesFromAas(
                getMandatoryElement(PROCESS_CREATE_BATCH_DT_USER_PROVIDED_PROPERTIES_ID_SHORT, input, DefaultSubmodelElementList.class));
        SubmodelElementList parameterUserProvidedProperty = getMandatoryElement(PROCESS_CREATE_BATCH_DT_USER_PROVIDED_PROPERTIES_ID_SHORT, inoutput, SubmodelElementList.class);
        try {
            Environment template = instantiateBatchTemplate(process.getId(), start, end, outputAmount, outputUnit, userProvidedPropertyValues);
            save(template);
            Submodel batchSubmodel = template.getSubmodels().stream()
                    .filter(x -> ReferenceHelper.equals(x.getSemanticId(), SMT_BATCH_SEMANTIC_ID))
                    .findFirst()
                    .get();
            AssetAdministrationShell aas = findParent(process.getId());
            aas.getSubmodels().add(ReferenceBuilder.forSubmodel(batchSubmodel));
            save(aas);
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
            throw new RuntimeException(String.format("Failed to create batch (processId: %s, reason: error instantiating batch template",
                    process.getId()), e);
        }
        catch (PersistenceException e) {
            throw new RuntimeException(String.format("Failed to create batch (processId: %s, reason: unable to add new submodel to AAS",
                    process.getId()), e);
        }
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
        EvaluationContextImpl evaluationContext = new EvaluationContextImpl(
                TemplateContext.builder()
                        .process(processSubmodel)
                        .batch(batchSubmodel)
                        .build(),
                serviceContext);

        return instantiateTemplate(evaluationContext, template, start, end, userProvidedPropertyValues);
    }
}

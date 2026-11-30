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

import static eu.bi0space.dt.faaast.service.smt.process.Constants.BATCH_CREATE_DPP_BATCH_ID_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.BATCH_CREATE_DPP_DPP_ENDPOINT_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.BATCH_END_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.BATCH_START_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.BATCH_USER_PROVIDED_PROPERTIES_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.PROCESS_BATCH_DT_TEMPLATE_SEMANTIC_ID;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.SMT_BATCH_DPP_SEMANTIC_ID;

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
import eu.bi0space.aas.templating.context.scope.DppContext;
import eu.bi0space.dt.faaast.service.smt.process.exception.MissingUserInputException;
import eu.bi0space.dt.faaast.service.smt.process.exception.TemplateException;
import eu.bi0space.dt.faaast.service.smt.process.model.LambdaConnectionOperationInfo;
import eu.bi0space.dt.faaast.service.smt.process.model.OperationInfo;
import java.io.ByteArrayInputStream;
import java.time.Instant;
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
public class BatchSubmodelTemplateProcessor extends QualifiedSubmodelTemplateProcessor {

    private static final Logger LOGGER = LoggerFactory.getLogger(BatchSubmodelTemplateProcessor.class);

    @Override
    public boolean accept(Submodel submodel) {
        return Objects.nonNull(submodel) && ReferenceHelper.equals(submodel.getSemanticId(), Constants.SMT_BATCH_SEMANTIC_ID);
    }


    @Override
    protected Map<String, OperationInfo> getOperationImplementations() {
        return Map.of(Constants.BATCH_CREATE_DPP_ID_SHORT, new LambdaConnectionOperationInfo(this::createDPPOperation));
    }


    private OperationVariable[] createDPPOperation(Submodel process, OperationVariable[] input, OperationVariable[] inoutput) {

        if (Objects.isNull(input) || input.length == 0) {
            throw new IllegalArgumentException("missing input arguments (expected: 1, found: 0)");
        }
        String batchId = getMandatoryProperty(BATCH_CREATE_DPP_BATCH_ID_ID_SHORT, DataTypeDefXsd.STRING, input).getValue();
        Map<Reference, String> userProvidedPropertyValues = userProvidedPropertiesFromAas(
                getMandatoryElement(BATCH_USER_PROVIDED_PROPERTIES_ID_SHORT, input, DefaultSubmodelElementList.class));
        SubmodelElementList parameterUserProvidedProperty = getMandatoryElement(BATCH_USER_PROVIDED_PROPERTIES_ID_SHORT, inoutput, SubmodelElementList.class);
        try {
            Environment template = instantiateDPPTemplate(process.getId(), batchId, userProvidedPropertyValues);
            save(template);
            Submodel dppSubmodel = template.getSubmodels().stream()
                    .filter(x -> ReferenceHelper.equals(x.getSemanticId(), SMT_BATCH_DPP_SEMANTIC_ID))
                    .findFirst()
                    .get();
            AssetAdministrationShell aas = findParent(process.getId());
            aas.getSubmodels().add(ReferenceBuilder.forSubmodel(dppSubmodel));
            save(aas);

            return new OperationVariable[] {
                    new DefaultOperationVariable.Builder()
                            .value(new DefaultProperty.Builder()
                                    .idShort(BATCH_CREATE_DPP_DPP_ENDPOINT_ID_SHORT)
                                    .value(getSubmodelEndpoint(dppSubmodel.getId()))
                                    .build())
                            .build()
            };
        }
        catch (MissingUserInputException e) {
            parameterUserProvidedProperty.setValue(userProvidedPropertiesAsAas(e.getUserProvidedProperties()));
            throw e;
        }
        catch (AmbiguousElementException | DeserializationException | ResourceNotFoundException e) {
            throw new RuntimeException(String.format("Failed to create dpp (processId: %s, reason: error instantiating batch dpp template",
                    process.getId()), e);
        }
        catch (PersistenceException e) {
            throw new RuntimeException(String.format("Failed to create dpp (processId: %s, reason: unable to add new submodel to AAS",
                    process.getId()), e);
        }
    }


    private Environment instantiateDPPTemplate(String processSubmodelId, String batchId, Map<Reference, String> userProvidedPropertyValues)
            throws AmbiguousElementException, DeserializationException, ResourceNotFoundException {
        // get batch SM
        Submodel processSubmodel = submodels.get(processSubmodelId);
        Submodel batchSubmodel = submodels.get(batchId);
        Blob dppTemplate = SemanticIdPath.builder()
                .semanticId(PROCESS_BATCH_DT_TEMPLATE_SEMANTIC_ID)
                .build()
                .resolveUnique(processSubmodel, Blob.class);
        Environment template = EnvironmentSerializationManager
                .deserializerFor(DataFormat.forContentType(MediaType.parse(dppTemplate.getContentType())))
                .read(new ByteArrayInputStream(dppTemplate.getValue()))
                .getEnvironment();
        // identify dpp submodel
        Submodel dppSubmodel = template.getSubmodels().stream()
                .filter(x -> ReferenceHelper.equals(x.getSemanticId(), SMT_BATCH_DPP_SEMANTIC_ID))
                .findFirst()
                .orElseThrow(() -> new TemplateException(String.format("batch DPP template must contain exactly one submodel with semanticId '%s'",
                        ReferenceHelper.asString(SMT_BATCH_DPP_SEMANTIC_ID))));

        // get batch metadata
        Instant start = Instant.parse(valueFrom(batchSubmodel, BATCH_START_ID_SHORT));
        Instant end = Instant.parse(valueFrom(batchSubmodel, BATCH_END_ID_SHORT));
        // TODO instantiateTemplate should accept List<Submodel> sourcesOfTruth and Submodel toInstantiate
        EvaluationContextImpl evaluationContext = new EvaluationContextImpl(
                DppContext.builder()
                        .process(processSubmodel)
                        .batch(batchSubmodel)
                        .dpp(dppSubmodel)
                        .build(),
                serviceContext);

        return instantiateTemplate(evaluationContext, template, start, end, userProvidedPropertyValues);
    }


    private String valueFrom(Submodel submodel, String rootIdShort) throws ResourceNotFoundException {
        return EnvironmentHelper.resolve(ReferenceBuilder.forSubmodel(submodel.getId(), rootIdShort), submodel, Property.class)
                .getValue();
    }
}

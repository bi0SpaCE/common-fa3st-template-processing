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

import de.fraunhofer.iosb.ilt.faaast.service.dataformat.DeserializationException;
import de.fraunhofer.iosb.ilt.faaast.service.model.dpp.DigitalProductPassport;
import de.fraunhofer.iosb.ilt.faaast.service.model.exception.AmbiguousElementException;
import de.fraunhofer.iosb.ilt.faaast.service.model.exception.PersistenceException;
import de.fraunhofer.iosb.ilt.faaast.service.model.exception.ResourceNotFoundException;
import de.fraunhofer.iosb.ilt.faaast.service.util.Ensure;
import de.fraunhofer.iosb.ilt.faaast.service.util.ReferenceHelper;
import eu.bi0space.aas.templating.context.EvaluationContext;
import eu.bi0space.aas.templating.context.EvaluationContextImpl;
import eu.bi0space.aas.templating.context.scope.DPPContext;
import eu.bi0space.dt.faaast.service.smt.process.exception.MissingUserInputException;
import eu.bi0space.dt.faaast.service.smt.process.exception.TemplateException;
import eu.bi0space.dt.faaast.service.smt.process.model.LambdaConnectionOperationInfo;
import eu.bi0space.dt.faaast.service.smt.process.model.OperationInfo;
import eu.bi0space.dt.faaast.service.smt.process.util.DPPHelper;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import org.eclipse.digitaltwin.aas4j.v3.model.DataTypeDefXsd;
import org.eclipse.digitaltwin.aas4j.v3.model.Environment;
import org.eclipse.digitaltwin.aas4j.v3.model.OperationVariable;
import org.eclipse.digitaltwin.aas4j.v3.model.Reference;
import org.eclipse.digitaltwin.aas4j.v3.model.Submodel;
import org.eclipse.digitaltwin.aas4j.v3.model.SubmodelElementList;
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
        Ensure.requireNonNull(input, "missing input arguments");

        String batchId = getMandatoryProperty(BATCH_CREATE_DPP_BATCH_ID_ID_SHORT, DataTypeDefXsd.STRING, input).getValue();
        Map<Reference, String> userProvidedPropertyValues = userProvidedPropertiesFromAas(
                getMandatoryElement(BATCH_USER_PROVIDED_PROPERTIES_ID_SHORT, input, DefaultSubmodelElementList.class));
        try {
            Environment template = instantiateDPPTemplate(process.getId(), batchId, userProvidedPropertyValues);
            save(template);
            Submodel dppSubmodel = template.getSubmodels().stream()
                    .filter(x -> ReferenceHelper.equals(x.getSemanticId(), SMT_BATCH_DPP_SEMANTIC_ID))
                    .findFirst()
                    .get();

            // TODO 1. DPP needs to be stored in own AAS. Use AAS from template?
            //         probably does not need to be two calls to DPPHelper.
            //      2. DPP context should have multiple submodels, as a DPP is 1x AAS and nx Submodels
            //         --> use DigitalProductPassport POJO?
            //      3. This will break ${dpp:...} references, as idShortPaths are not unique

            DigitalProductPassport dpp = DPPHelper.from(dppSubmodel);

            save(DPPHelper.asEnvironment(dpp));

            return outputVariablesFrom(BATCH_CREATE_DPP_DPP_ENDPOINT_ID_SHORT, dppSubmodel.getId());
        }
        catch (MissingUserInputException e) {
            SubmodelElementList parameterUserProvidedProperty = getMandatoryElement(BATCH_USER_PROVIDED_PROPERTIES_ID_SHORT, inoutput, SubmodelElementList.class);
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
            throws MissingUserInputException, AmbiguousElementException, DeserializationException, ResourceNotFoundException {
        Submodel processSubmodel = submodels.get(processSubmodelId);
        Submodel batchSubmodel = submodels.get(batchId);
        Environment template = extractTemplate(processSubmodel, PROCESS_BATCH_DT_TEMPLATE_SEMANTIC_ID);
        if (Objects.isNull(template)
                || template.getSubmodels().isEmpty()
                || template.getAssetAdministrationShells().size() != 1) {
            throw new TemplateException("templates must contain at least 1 submodel and at most 1 AAS");
        }

        // get batch metadata
        Instant start = Instant.parse(getProperty(batchSubmodel, BATCH_START_ID_SHORT).getValue());
        Instant end = Instant.parse(getProperty(batchSubmodel, BATCH_END_ID_SHORT).getValue());
        EvaluationContext evaluationContext = new EvaluationContextImpl(
                DPPContext.builder()
                        .process(processSubmodel)
                        .batch(batchSubmodel)
                        .dpp(DPPHelper.from(template))
                        .build(),
                serviceContext);

        return instantiateTemplate(evaluationContext, template, start, end, userProvidedPropertyValues);
    }
}

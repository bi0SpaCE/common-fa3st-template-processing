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
package eu.bi0space.template.processing.fixture.faaast;

import static org.junit.Assert.assertTrue;

import de.fraunhofer.iosb.ilt.faaast.service.ServiceContext;
import de.fraunhofer.iosb.ilt.faaast.service.assetconnection.AssetConnectionException;
import de.fraunhofer.iosb.ilt.faaast.service.config.CoreConfig;
import de.fraunhofer.iosb.ilt.faaast.service.exception.ConfigurationException;
import de.fraunhofer.iosb.ilt.faaast.service.exception.EndpointException;
import de.fraunhofer.iosb.ilt.faaast.service.submodeltemplate.SubmodelTemplateProcessor;
import de.fraunhofer.iosb.ilt.faaast.service.submodeltemplate.SubmodelTemplateProcessorConfig;
import de.fraunhofer.iosb.ilt.faaast.service.util.ReferenceBuilder;
import eu.bi0space.template.processing.fixture.aas.AasTemplates;
import eu.bi0space.template.processing.fixture.faaast.persistence.CollectingPersistenceListener;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import org.eclipse.digitaltwin.aas4j.v3.model.AssetAdministrationShell;
import org.eclipse.digitaltwin.aas4j.v3.model.OperationVariable;
import org.eclipse.digitaltwin.aas4j.v3.model.Reference;
import org.eclipse.digitaltwin.aas4j.v3.model.Submodel;


/**
 * Wires a submodel template processor against a FA³ST {@link ServiceContext} and records everything the processor
 * persists. The environment's submodels are served as content of a single AAS (the implicit link between e.g. a
 * process and its batches) and the submodel to register is passed to the processor via accept/add.
 *
 * @param <T> the type of the processor configuration
 */
public final class ProcessingEnvironment<T extends SubmodelTemplateProcessorConfig> {

    private final SubmodelTemplateProcessor<T> processor;
    private final ServiceContext serviceContext;
    private final Submodel submodel;
    private final CollectingPersistenceListener persistence;
    private boolean connectionsStarted;

    private ProcessingEnvironment(
            SubmodelTemplateProcessor<T> processor,
            ServiceContext serviceContext,
            Submodel submodel,
            CollectingPersistenceListener persistence) {
        this.processor = processor;
        this.serviceContext = serviceContext;
        this.submodel = submodel;
        this.persistence = persistence;
    }


    /**
     * Serves the given submodels as content of one AAS, wires the given processor against a FA³ST service context and
     * prepares it to register the given submodel.
     *
     * @param <T> the type of the processor configuration
     * @param processor the processor under test
     * @param config the configuration of the processor
     * @param environmentSubmodels the submodels of the environment
     * @param submodelToRegister the submodel to register with the processor
     * @return the started environment
     * @throws ConfigurationException if configuring the service context fails
     * @throws EndpointException if starting the endpoint fails
     */
    public static <T extends SubmodelTemplateProcessorConfig> ProcessingEnvironment<T> start(
                                                                                             SubmodelTemplateProcessor<T> processor,
                                                                                             T config,
                                                                                             List<Submodel> environmentSubmodels,
                                                                                             Submodel submodelToRegister)
            throws ConfigurationException, EndpointException {
        AssetAdministrationShell holder = AasTemplates.holderFor(environmentSubmodels.toArray(Submodel[]::new));
        CollectingPersistenceListener persistence = new CollectingPersistenceListener(holder, environmentSubmodels);
        ServiceContext serviceContext = ServiceContextFixture.get(persistence);

        processor.init(CoreConfig.DEFAULT, config, serviceContext);

        return new ProcessingEnvironment<>(processor, serviceContext, submodelToRegister, persistence);
    }


    /**
     * Whether the processor accepts the given submodel.
     *
     * @param submodel the submodel to check
     * @return whether the submodel is accepted
     */
    public boolean accepts(Submodel submodel) {
        return processor.accept(submodel);
    }


    /**
     * Registers the environment's submodel with the processor.
     *
     * @return whether the submodel was accepted
     */
    public boolean registerSubmodel() {
        boolean accepted = processor.accept(submodel);
        if (accepted) {
            processor.add(submodel);
        }
        return accepted;
    }


    /**
     * Whether the asset connection manager has an operation provider for the operation.
     *
     * @param operationIdShort the idShort of the operation
     * @return whether an operation provider is registered
     */
    public boolean hasOperationProvider(String operationIdShort) {
        return serviceContext.getAssetConnectionManager().hasOperationProvider(operationReference(operationIdShort));
    }


    /**
     * Invokes the operation with the given inputs and inoutput variables via the asset connection manager, starting
     * the asset connections once.
     *
     * @param operationIdShort the idShort of the operation
     * @param inputs the operation input variables
     * @param inoutputs the operation inoutput variables
     * @return the operation result
     * @throws AssetConnectionException if invoking the operation fails
     */
    public OperationVariable[] invoke(String operationIdShort, OperationVariable[] inputs, OperationVariable[] inoutputs) throws AssetConnectionException {
        startAssetConnections();
        var operationResult = serviceContext.getAssetConnectionManager().invoke(operationReference(operationIdShort), inputs, inoutputs);
        assertTrue(operationResult.isPresent());
        return operationResult.get();
    }


    /**
     * The shells the processor has persisted.
     *
     * @return the persisted shells
     */
    public List<AssetAdministrationShell> savedShells() {
        return persistence.getSavedShells();
    }


    /**
     * The submodels the processor has persisted.
     *
     * @return the persisted submodels
     */
    public List<Submodel> savedSubmodels() {
        return persistence.getSavedSubmodels();
    }


    /**
     * The persisted shell with the given id.
     *
     * @param id the id of the shell
     * @return the persisted shell
     * @throws NoSuchElementException if no such shell was persisted
     */
    public AssetAdministrationShell savedShell(String id) {
        return persistence.getSavedShells().stream()
                .filter(x -> Objects.equals(x.getId(), id))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException(String.format("no shell with id '%s' was persisted", id)));
    }


    /**
     * The persisted submodel with the given id.
     *
     * @param id the id of the submodel
     * @return the persisted submodel
     * @throws NoSuchElementException if no such submodel was persisted
     */
    public Submodel savedSubmodel(String id) {
        return persistence.getSavedSubmodels().stream()
                .filter(x -> Objects.equals(x.getId(), id))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException(String.format("no submodel with id '%s' was persisted", id)));
    }


    private Reference operationReference(String operationIdShort) {
        return new ReferenceBuilder()
                .submodel(submodel)
                .element(operationIdShort)
                .build();
    }


    private void startAssetConnections() throws AssetConnectionException {
        if (!connectionsStarted) {
            serviceContext.getAssetConnectionManager().start();
            connectionsStarted = true;
        }
    }
}

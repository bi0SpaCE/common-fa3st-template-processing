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
package eu.bi0space.template.processing.fixture.faaast.persistence;

import de.fraunhofer.iosb.ilt.faaast.service.model.api.modifier.QueryModifier;
import de.fraunhofer.iosb.ilt.faaast.service.model.api.paging.Page;
import de.fraunhofer.iosb.ilt.faaast.service.model.api.paging.PagingInfo;
import de.fraunhofer.iosb.ilt.faaast.service.model.exception.ResourceNotFoundException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.eclipse.digitaltwin.aas4j.v3.model.AssetAdministrationShell;
import org.eclipse.digitaltwin.aas4j.v3.model.Reference;
import org.eclipse.digitaltwin.aas4j.v3.model.Submodel;


/**
 * Serves a single AAS with its submodels and records all shells and submodels the processor persists.
 */
public final class CollectingPersistenceListener implements PersistenceListener {

    private final AssetAdministrationShell holder;
    private final List<Submodel> submodels;
    private final List<AssetAdministrationShell> savedShells = new ArrayList<>();
    private final List<Submodel> savedSubmodels = new ArrayList<>();

    /**
     * Serves the given submodels as content of the given AAS and records everything that gets persisted.
     *
     * @param holder the AAS holding the submodels
     * @param submodels the submodels served by this persistence
     */
    public CollectingPersistenceListener(AssetAdministrationShell holder, List<Submodel> submodels) {
        this.holder = holder;
        this.submodels = submodels;
    }


    /**
     * The shells persisted so far.
     *
     * @return the persisted shells
     */
    public List<AssetAdministrationShell> getSavedShells() {
        return savedShells;
    }


    /**
     * The submodels persisted so far.
     *
     * @return the persisted submodels
     */
    public List<Submodel> getSavedSubmodels() {
        return savedSubmodels;
    }


    @Override
    public Submodel getSubmodel(String id, QueryModifier modifier) throws ResourceNotFoundException {
        return submodels.stream()
                .filter(x -> Objects.equals(x.getId(), id))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException(String.format("no submodel with id '%s'", id)));
    }


    @Override
    public AssetAdministrationShell getAssetAdministrationShell(String id, QueryModifier modifier) throws ResourceNotFoundException {
        for (AssetAdministrationShell shell: savedShells) {
            if (Objects.equals(shell.getId(), id)) {
                return shell;
            }
        }
        if (Objects.equals(holder.getId(), id)) {
            return holder;
        }
        throw new ResourceNotFoundException(String.format("no shell with id '%s'", id));
    }


    @Override
    public Page<Reference> getSubmodelRefs(String id, PagingInfo paging) throws ResourceNotFoundException {
        if (Objects.equals(holder.getId(), id)) {
            return Page.of(new ArrayList<>(holder.getSubmodels()));
        }
        throw new ResourceNotFoundException(String.format("no shell with id '%s'", id));
    }


    @Override
    public Page<AssetAdministrationShell> getAllAssetAdministrationShells(QueryModifier modifier, PagingInfo paging) {
        return Page.of(holder);
    }


    @Override
    public void save(AssetAdministrationShell shell) {
        savedShells.add(shell);
    }


    @Override
    public void save(Submodel submodel) {
        savedSubmodels.add(submodel);
    }
}

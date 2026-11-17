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
package eu.bi0space.dt.faaast.service.smt.process.model;

import de.fraunhofer.iosb.ilt.faaast.service.ServiceContext;
import org.eclipse.digitaltwin.aas4j.v3.model.Reference;


/**
 * Store information about the logic of an operation and enables creating and removing it from the
 * AssetConnectionmanager.
 */
public interface OperationInfo {

    /**
     * Create an operation provider for given reference with the logic provided by this class.
     *
     * @param reference the reference to the actual operation
     * @param serviceContext the service context
     */
    public void create(Reference reference, ServiceContext serviceContext);


    /**
     * Deletes an operation provider for given reference.
     *
     * @param reference the reference to the actual operation
     * @param serviceContext the service context
     */
    public void delete(Reference reference, ServiceContext serviceContext);
}

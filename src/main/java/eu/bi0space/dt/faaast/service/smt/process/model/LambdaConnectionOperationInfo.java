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
import de.fraunhofer.iosb.ilt.faaast.service.assetconnection.lambda.provider.LambdaOperationProvider;
import de.fraunhofer.iosb.ilt.faaast.service.model.api.modifier.QueryModifier;
import de.fraunhofer.iosb.ilt.faaast.service.model.exception.PersistenceException;
import de.fraunhofer.iosb.ilt.faaast.service.model.exception.ResourceNotFoundException;
import de.fraunhofer.iosb.ilt.faaast.service.util.ReferenceHelper;
import org.apache.commons.lang3.function.TriFunction;
import org.eclipse.digitaltwin.aas4j.v3.model.KeyTypes;
import org.eclipse.digitaltwin.aas4j.v3.model.OperationVariable;
import org.eclipse.digitaltwin.aas4j.v3.model.Reference;
import org.eclipse.digitaltwin.aas4j.v3.model.Submodel;


/**
 * Stores operation logic as a lambda function.
 */
public class LambdaConnectionOperationInfo implements OperationInfo {
    private final TriFunction<Submodel, OperationVariable[], OperationVariable[], OperationVariable[]> handler;

    public LambdaConnectionOperationInfo(TriFunction<Submodel, OperationVariable[], OperationVariable[], OperationVariable[]> handler) {
        this.handler = handler;
    }


    public TriFunction<Submodel, OperationVariable[], OperationVariable[], OperationVariable[]> getHandler() {
        return handler;
    }


    @Override
    public void create(Reference reference, ServiceContext serviceContext) {
        serviceContext.getAssetConnectionManager().registerLambdaOperationProvider(
                reference,
                LambdaOperationProvider.builder()
                        .handle((input, inoutput) -> {
                            try {
                                Submodel submodel = serviceContext.getPersistence().getSubmodel(
                                        ReferenceHelper.findFirstKeyType(reference, KeyTypes.SUBMODEL),
                                        QueryModifier.MINIMAL);
                                return handler.apply(submodel, input, inoutput);
                            }
                            catch (PersistenceException | ResourceNotFoundException e) {
                                throw new RuntimeException("failed to create operation provider", e);
                            }
                        })
                        .build());
    }


    @Override
    public void delete(Reference reference, ServiceContext serviceContext) {
        serviceContext.getAssetConnectionManager().unregisterLambdaOperationProvider(reference);
    }
}

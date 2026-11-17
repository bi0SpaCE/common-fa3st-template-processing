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
import de.fraunhofer.iosb.ilt.faaast.service.assetconnection.AssetConnectionConfig;
import java.util.List;
import java.util.function.Function;
import org.eclipse.digitaltwin.aas4j.v3.model.Reference;


/**
 * Stores operation logic as an asset connection.
 */
public class AssetConnectionOperationInfo implements OperationInfo {
    private final Function<Reference, AssetConnectionConfig> config;

    public AssetConnectionOperationInfo(Function<Reference, AssetConnectionConfig> config) {
        this.config = config;
    }


    public Function<Reference, AssetConnectionConfig> getConfig() {
        return config;
    }


    @Override
    public void create(Reference reference, ServiceContext serviceContext) {
        serviceContext.getAssetConnectionManager().updateConnections(List.of(), List.of(config.apply(reference)));
    }


    @Override
    public void delete(Reference reference, ServiceContext serviceContext) {
        serviceContext.getAssetConnectionManager().updateConnections(List.of(config.apply(reference)), List.of());
    }
}

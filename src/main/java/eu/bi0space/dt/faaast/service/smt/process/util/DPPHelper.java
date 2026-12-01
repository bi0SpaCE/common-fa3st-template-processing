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
package eu.bi0space.dt.faaast.service.smt.process.util;

import de.fraunhofer.iosb.ilt.faaast.service.model.dpp.DigitalProductPassport;
import de.fraunhofer.iosb.ilt.faaast.service.util.Ensure;
import de.fraunhofer.iosb.ilt.faaast.service.util.ReferenceBuilder;
import de.fraunhofer.iosb.ilt.faaast.service.util.ReferenceHelper;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.eclipse.digitaltwin.aas4j.v3.model.AssetAdministrationShell;
import org.eclipse.digitaltwin.aas4j.v3.model.Environment;
import org.eclipse.digitaltwin.aas4j.v3.model.Reference;
import org.eclipse.digitaltwin.aas4j.v3.model.Submodel;
import org.eclipse.digitaltwin.aas4j.v3.model.SubmodelElement;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultAssetAdministrationShell;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultEnvironment;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultProperty;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultSubmodel;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultSubmodelElementList;


public class DPPHelper {

    // TODO Duplicate from AbstractDppRequestHandler.java
    private static final Reference DPP_METADATA_SUBMODEL_SEMANTIC_ID = ReferenceBuilder.global("https://admin-shell.io/idta/cds/dppMetadata/1");
    private static final Reference CONTENT_SPECIFICATION_IDS_SEMANTIC_ID = ReferenceBuilder.global("https://admin-shell.io/idta/cds/contentSpecificationIds/1");

    private DPPHelper() {}


    public static Environment asEnvironment(DigitalProductPassport dpp) {
        return new DefaultEnvironment.Builder()
                .assetAdministrationShells(dpp.getAAS())
                // Order is relevant here
                .submodels(dpp.getContents())
                .submodels(dpp.getMetadata())
                .build();
    }


    public static DigitalProductPassport from(Submodel submodel) {
        return DigitalProductPassport.builder()
                .aas(aasFor(submodel))
                .metadata(metadataFor(submodel))
                .content(submodel)
                .build();
    }


    public static DigitalProductPassport from(Environment environment) {
        Ensure.require(environment.getAssetAdministrationShells().size() == 1, "DPP environment needs exactly one shell");

        return DigitalProductPassport.builder()
                .aas(environment.getAssetAdministrationShells().stream().findFirst().orElseThrow())
                .metadata(findMetadataSubmodel(environment.getSubmodels()).orElse(metadataFor(environment.getSubmodels())))
                .contents(withoutMetadata(environment.getSubmodels()))
                .build();
    }


    private static AssetAdministrationShell aasFor(Submodel submodel) {
        return new DefaultAssetAdministrationShell.Builder()
                .id(UUID.randomUUID().toString())
                .submodels(ReferenceBuilder.forSubmodel(submodel))
                .build();
    }


    private static List<Submodel> withoutMetadata(List<Submodel> submodels) {
        return submodels.stream()
                .filter(DPPHelper::isNotMetadata)
                .toList();
    }


    private static Optional<Submodel> findMetadataSubmodel(List<Submodel> submodels) {
        return submodels.stream()
                .filter(DPPHelper::isMetadata)
                .findFirst();
    }


    private static Submodel metadataFor(Submodel submodel) {
        return metadataFor(List.of(submodel));
    }


    private static Submodel metadataFor(List<Submodel> submodels) {
        return new DefaultSubmodel.Builder()
                .id(UUID.randomUUID().toString())
                .semanticId(DPP_METADATA_SUBMODEL_SEMANTIC_ID)
                .submodelElements(new DefaultSubmodelElementList.Builder()
                        .semanticId(CONTENT_SPECIFICATION_IDS_SEMANTIC_ID)
                        .value(submodels.stream()
                                .map(sm -> (SubmodelElement) new DefaultProperty.Builder()
                                        .value(ReferenceHelper.asString(sm.getSemanticId()))
                                        .build())
                                .toList())
                        .build())
                .build();
    }


    private static boolean isNotMetadata(Submodel sm) {
        return !isMetadata(sm);
    }


    private static boolean isMetadata(Submodel sm) {
        return Objects.equals(DPP_METADATA_SUBMODEL_SEMANTIC_ID, sm.getSemanticId());
    }
}

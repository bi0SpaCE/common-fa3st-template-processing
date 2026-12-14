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
package eu.bi0space.template.processing.config;

import de.fraunhofer.iosb.ilt.faaast.service.submodeltemplate.SubmodelTemplateProcessorConfig;
import eu.bi0space.template.processing.AbstractTemplatingSubmodelTemplateProcessor;
import java.util.Objects;
import org.eclipse.digitaltwin.aas4j.v3.model.builder.ExtendableBuilder;


/**
 * Configuration class for {@link AbstractTemplatingSubmodelTemplateProcessor}.
 */
public abstract class AbstractTemplateProcessingConfig<T extends AbstractTemplatingSubmodelTemplateProcessor> extends SubmodelTemplateProcessorConfig<T> {

    private DCOFConfig dataCollectionConfig;
    private String preferredLanguage;

    public DCOFConfig getDataCollectionConfig() {
        return dataCollectionConfig;
    }


    public void setDataCollectionConfig(DCOFConfig dataCollectionConfig) {
        this.dataCollectionConfig = dataCollectionConfig;
    }


    public String getPreferredLanguage() {
        return preferredLanguage;
    }


    public void setPreferredLanguage(String preferredLanguage) {
        this.preferredLanguage = preferredLanguage;
    }


    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        AbstractTemplateProcessingConfig other = (AbstractTemplateProcessingConfig) o;
        return Objects.equals(dataCollectionConfig, other.dataCollectionConfig)
                && Objects.equals(preferredLanguage, other.preferredLanguage);
    }


    @Override
    public int hashCode() {
        return Objects.hash(preferredLanguage);
    }

    public abstract static class AbstractBuilder<T extends AbstractTemplatingSubmodelTemplateProcessor, C extends AbstractTemplateProcessingConfig<T>, B extends AbstractBuilder<T, C, B>>
            extends
            ExtendableBuilder<C, B> {

        public B dataCollectionConfig(DCOFConfig dataCollectionConfig) {
            getBuildingInstance().setDataCollectionConfig(dataCollectionConfig);
            return getSelf();
        }


        public B preferredLanguage(String preferredLanguage) {
            getBuildingInstance().setPreferredLanguage(preferredLanguage);
            return getSelf();
        }
    }
}

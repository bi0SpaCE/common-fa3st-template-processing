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
package eu.bi0space.dt.faaast.service.smt.process.config;

import de.fraunhofer.iosb.ilt.faaast.service.submodeltemplate.SubmodelTemplateProcessorConfig;
import eu.bi0space.dt.faaast.service.smt.process.ProcessSubmodelTemplateProcessor;
import eu.bi0space.dt.faaast.service.smt.process.QualifiedSubmodelTemplateProcessor;

import java.util.Objects;


/**
 * Configuration class for {@link ProcessSubmodelTemplateProcessor}.
 */
public class QualifiedSubmodelTemplateProcessorConfig extends SubmodelTemplateProcessorConfig<QualifiedSubmodelTemplateProcessor> {

    private DCOFConfig dataCollectionConfig;
    private DigitalTaggingConfig digitalTaggingConfig;
    private MFTConfig materialFlowConfig;
    private SCESConfig scesConfig;
    private String preferredLanguage;

    public DCOFConfig getDataCollectionConfig() {
        return dataCollectionConfig;
    }


    public void setDataCollectionConfig(DCOFConfig dataCollectionConfig) {
        this.dataCollectionConfig = dataCollectionConfig;
    }


    public DigitalTaggingConfig getDigitalTaggingConfig() {
        return digitalTaggingConfig;
    }


    public void setDigitalTaggingConfig(DigitalTaggingConfig digitalTaggingConfig) {
        this.digitalTaggingConfig = digitalTaggingConfig;
    }


    public MFTConfig getMaterialFlowConfig() {
        return materialFlowConfig;
    }


    public void setMaterialFlowConfig(MFTConfig materialFlowConfig) {
        this.materialFlowConfig = materialFlowConfig;
    }


    public SCESConfig getScesConfig() {
        return scesConfig;
    }


    public void setScesConfig(SCESConfig scesConfig) {
        this.scesConfig = scesConfig;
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
        QualifiedSubmodelTemplateProcessorConfig other = (QualifiedSubmodelTemplateProcessorConfig) o;
        return Objects.equals(dataCollectionConfig, other.dataCollectionConfig)
                && Objects.equals(digitalTaggingConfig, other.digitalTaggingConfig)
                && Objects.equals(materialFlowConfig, other.materialFlowConfig)
                && Objects.equals(scesConfig, other.scesConfig)
                && Objects.equals(preferredLanguage, other.preferredLanguage);
    }


    @Override
    public int hashCode() {
        return Objects.hash(dataCollectionConfig, digitalTaggingConfig, materialFlowConfig, scesConfig, preferredLanguage);
    }


    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private DCOFConfig dataCollectionConfig;
        private DigitalTaggingConfig digitalTaggingConfig;
        private MFTConfig materialFlowConfig;
        private SCESConfig scesConfig;
        private String preferredLanguage;

        private Builder() {}


        public Builder dataCollectionConfig(DCOFConfig dataCollectionConfig) {
            this.dataCollectionConfig = dataCollectionConfig;
            return this;
        }


        public Builder digitalTaggingConfig(DigitalTaggingConfig digitalTaggingConfig) {
            this.digitalTaggingConfig = digitalTaggingConfig;
            return this;
        }


        public Builder materialFlowConfig(MFTConfig materialFlowConfig) {
            this.materialFlowConfig = materialFlowConfig;
            return this;
        }


        public Builder scesConfig(SCESConfig scesConfig) {
            this.scesConfig = scesConfig;
            return this;
        }


        public Builder preferredLanguage(String preferredLanguage) {
            this.preferredLanguage = preferredLanguage;
            return this;
        }


        public QualifiedSubmodelTemplateProcessorConfig build() {
            QualifiedSubmodelTemplateProcessorConfig config = new QualifiedSubmodelTemplateProcessorConfig();

            config.setDataCollectionConfig(dataCollectionConfig);
            config.setDigitalTaggingConfig(digitalTaggingConfig);
            config.setMaterialFlowConfig(materialFlowConfig);
            config.setScesConfig(scesConfig);
            config.setPreferredLanguage(preferredLanguage);

            return config;
        }
    }
}

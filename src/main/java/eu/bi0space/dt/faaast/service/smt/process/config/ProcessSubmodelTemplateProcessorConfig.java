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
import java.util.Objects;


/**
 * Configuration class for {@link ProcessSubmodelTemplateProcessor}.
 */
public class ProcessSubmodelTemplateProcessorConfig extends SubmodelTemplateProcessorConfig<ProcessSubmodelTemplateProcessor> {

    private DCOFConfig dataCollectionConfig;
    private DigitalTaggingConfig digitalTaggingConfig;
    private MFTConfig materialFlowConfig;
    private SCESConfig scesConfig;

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


    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        ProcessSubmodelTemplateProcessorConfig other = (ProcessSubmodelTemplateProcessorConfig) o;
        return Objects.equals(getDataCollectionConfig(), other.getDataCollectionConfig())
                && Objects.equals(getDigitalTaggingConfig(), other.getDigitalTaggingConfig())
                && Objects.equals(getMaterialFlowConfig(), other.getMaterialFlowConfig())
                && Objects.equals(getScesConfig(), other.getScesConfig());
    }


    @Override
    public int hashCode() {
        return Objects.hash(getDataCollectionConfig(), getDigitalTaggingConfig(), getMaterialFlowConfig(), getScesConfig());
    }
}

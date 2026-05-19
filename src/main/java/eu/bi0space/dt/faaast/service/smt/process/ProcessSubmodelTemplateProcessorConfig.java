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

import de.fraunhofer.iosb.ilt.faaast.service.submodeltemplate.SubmodelTemplateProcessorConfig;
import java.util.Objects;
import org.eclipse.digitaltwin.aas4j.v3.model.builder.ExtendableBuilder;


/**
 * Configuration class for {@link ProcessSubmodelTemplateProcessor}.
 */
public class ProcessSubmodelTemplateProcessorConfig extends SubmodelTemplateProcessorConfig<ProcessSubmodelTemplateProcessor> {

    private String dataCollectionAndObservationFrameworkRestEndpoint;
    private String dataCollectionAndObservationFrameworkMqttEndpoint;
    private String taggingEndpoint;
    private String tracingEndpoint;

    public String getDataCollectionAndObservationFrameworkRestEndpoint() {
        return dataCollectionAndObservationFrameworkRestEndpoint;
    }


    public void setDataCollectionAndObservationFrameworkRestEndpoint(String dataCollectionAndObservationFrameworkRestEndpoint) {
        this.dataCollectionAndObservationFrameworkRestEndpoint = dataCollectionAndObservationFrameworkRestEndpoint;
    }


    public String getDataCollectionAndObservationFrameworkMqttEndpoint() {
        return dataCollectionAndObservationFrameworkMqttEndpoint;
    }


    public void setDataCollectionAndObservationFrameworkMqttEndpoint(String dataCollectionAndObservationFrameworkMqttEndpoint) {
        this.dataCollectionAndObservationFrameworkMqttEndpoint = dataCollectionAndObservationFrameworkMqttEndpoint;
    }


    public String getTaggingEndpoint() {
        return taggingEndpoint;
    }


    public void setTaggingEndpoint(String taggingEndpoint) {
        this.taggingEndpoint = taggingEndpoint;
    }


    public String getTracingEndpoint() {
        return tracingEndpoint;
    }


    public void setTracingEndpoint(String tracingEndpoint) {
        this.tracingEndpoint = tracingEndpoint;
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
        return Objects.equals(dataCollectionAndObservationFrameworkRestEndpoint, other.dataCollectionAndObservationFrameworkRestEndpoint)
                && Objects.equals(dataCollectionAndObservationFrameworkMqttEndpoint, other.dataCollectionAndObservationFrameworkMqttEndpoint)
                && Objects.equals(taggingEndpoint, other.taggingEndpoint)
                && Objects.equals(tracingEndpoint, other.tracingEndpoint);
    }


    @Override
    public int hashCode() {
        return Objects.hash(
                dataCollectionAndObservationFrameworkRestEndpoint,
                dataCollectionAndObservationFrameworkMqttEndpoint,
                taggingEndpoint,
                tracingEndpoint);
    }


    public static Builder builder() {
        return new Builder();
    }

    public static class Builder extends ExtendableBuilder<ProcessSubmodelTemplateProcessorConfig, Builder> {

        @Override
        protected Builder getSelf() {
            return this;
        }


        @Override
        protected ProcessSubmodelTemplateProcessorConfig newBuildingInstance() {
            return new ProcessSubmodelTemplateProcessorConfig();
        }


        public Builder dataCollectionAndObservationFrameworkRestEndpoint(String value) {
            getBuildingInstance().setDataCollectionAndObservationFrameworkRestEndpoint(value);
            return getSelf();
        }


        public Builder dataCollectionAndObservationFrameworkMqttEndpoint(String value) {
            getBuildingInstance().setDataCollectionAndObservationFrameworkMqttEndpoint(value);
            return getSelf();
        }


        public Builder taggingEndpoint(String value) {
            getBuildingInstance().setTaggingEndpoint(value);
            return getSelf();
        }


        public Builder tracingEndpoint(String value) {
            getBuildingInstance().setTracingEndpoint(value);
            return getSelf();
        }

    }

}

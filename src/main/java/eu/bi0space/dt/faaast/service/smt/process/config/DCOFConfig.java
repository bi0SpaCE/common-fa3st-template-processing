/*
 * Copyright (c) 2024 Fraunhofer IOSB, eine rechtlich nicht selbstaendige
 * Einrichtung der Fraunhofer-Gesellschaft zur Foerderung der angewandten
 * Forschung e.V.
 * 
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *     http://www.apache.org/licenses/LICENSE-2.0
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package eu.bi0space.dt.faaast.service.smt.process.config;



public record DCOFConfig(
        String restEndpoint,
        String mqttEndpoint,
        String mqttUsername,
        String mqttPassword,
        String company
) {
    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private String restEndpoint;
        private String mqttEndpoint;
        private String mqttUsername;
        private String mqttPassword;
        private String company;

        private Builder() {}

        public Builder restEndpoint(String restEndpoint) {
            this.restEndpoint = restEndpoint;
            return this;
        }

        public Builder mqttEndpoint(String mqttEndpoint) {
            this.mqttEndpoint = mqttEndpoint;
            return this;
        }

        public Builder mqttUsername(String mqttUsername) {
            this.mqttUsername = mqttUsername;
            return this;
        }

        public Builder mqttPassword(String mqttPassword) {
            this.mqttPassword = mqttPassword;
            return this;
        }

        public Builder company(String company) {
            this.company = company;
            return this;
        }

        public DCOFConfig build() {
            return new DCOFConfig(
                    restEndpoint,
                    mqttEndpoint,
                    mqttUsername,
                    mqttPassword,
                    company
            );
        }
    }
}

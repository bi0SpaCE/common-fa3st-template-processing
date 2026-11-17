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

import java.util.Objects;


public class DCOFConfig {
    private String restEndpoint;
    private String mqttEndpoint;
    private String mqttUsername;
    private String mqttPassword;
    private String company;

    public String getRestEndpoint() {
        return restEndpoint;
    }


    public void setRestEndpoint(String restEndpoint) {
        this.restEndpoint = restEndpoint;
    }


    public String getMqttEndpoint() {
        return mqttEndpoint;
    }


    public void setMqttEndpoint(String mqttEndpoint) {
        this.mqttEndpoint = mqttEndpoint;
    }


    public String getMqttUsername() {
        return mqttUsername;
    }


    public void setMqttUsername(String mqttUsername) {
        this.mqttUsername = mqttUsername;
    }


    public String getMqttPassword() {
        return mqttPassword;
    }


    public void setMqttPassword(String mqttPassword) {
        this.mqttPassword = mqttPassword;
    }


    public String getCompany() {
        return company;
    }


    public void setCompany(String company) {
        this.company = company;
    }


    @Override
    public int hashCode() {
        return Objects.hash(
                restEndpoint,
                mqttEndpoint,
                mqttUsername,
                mqttPassword,
                company);
    }


    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null) {
            return false;
        }
        if (getClass() != obj.getClass()) {
            return false;
        }
        final DCOFConfig other = (DCOFConfig) obj;
        return Objects.equals(restEndpoint, other.restEndpoint)
                && Objects.equals(mqttEndpoint, other.mqttEndpoint)
                && Objects.equals(mqttUsername, other.mqttUsername)
                && Objects.equals(mqttPassword, other.mqttPassword)
                && Objects.equals(company, other.company);
    }

}

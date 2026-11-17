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

import java.util.Objects;


/**
 * Represents how a sensor is linked to live data.
 */
public class SensorLink {
    private SensorLinkType type;
    private String sensorId;
    private String property;

    public SensorLink() {

    }


    public SensorLink(SensorLinkType type, String sensorId, String property) {
        this.type = type;
        this.sensorId = sensorId;
        this.property = property;
    }


    public SensorLinkType getType() {
        return type;
    }


    public void setType(SensorLinkType type) {
        this.type = type;
    }


    public String getSensorId() {
        return sensorId;
    }


    public void setSensorId(String sensorId) {
        this.sensorId = sensorId;
    }


    public String getProperty() {
        return property;
    }


    public void setProperty(String property) {
        this.property = property;
    }


    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        SensorLink that = (SensorLink) o;
        return Objects.equals(type, that.type)
                && Objects.equals(sensorId, that.sensorId)
                && Objects.equals(property, that.property);
    }


    @Override
    public int hashCode() {
        return Objects.hash(type, sensorId, property);
    }

}

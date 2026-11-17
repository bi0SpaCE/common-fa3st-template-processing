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

import java.util.stream.Stream;


/**
 * Describes the type of sensor linkage.
 */
public enum SensorLinkType {
    MQTT("mqtt"),
    HTTP_POLL("http-poll");

    private final String name;

    private SensorLinkType(String value) {
        this.name = value;
    }


    public String getName() {
        return name;
    }


    /**
     * Creates a new instance by parsing the string.
     *
     * @param value the string to parse
     * @return the corresponding instance
     * @throws IllegalArgumentException if there is no matching entry
     */
    public static SensorLinkType fromString(String value) {
        return Stream.of(SensorLinkType.values())
                .filter(x -> x.getName().equalsIgnoreCase(value))
                .findAny()
                .orElseThrow(() -> new IllegalArgumentException(String.format("unkown sensor link type: %s", value)));
    }
}

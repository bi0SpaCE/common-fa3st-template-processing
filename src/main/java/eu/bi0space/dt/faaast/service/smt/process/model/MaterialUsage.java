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
package eu.bi0space.dt.faaast.service.smt.process.model;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import eu.bi0space.dt.faaast.service.smt.process.serialization.OffsetDateTimeDeserializer;
import java.time.OffsetDateTime;

/**
 * Represents the material usage information from material flow tracing.
 */
public record MaterialUsage(
        String id,
        String name,
        String type,
        String batchNo,
        String unit,
        Double amountCurrent,
        Double amountOriginal,
        @JsonDeserialize(using = OffsetDateTimeDeserializer.class)
        OffsetDateTime arrival){

}

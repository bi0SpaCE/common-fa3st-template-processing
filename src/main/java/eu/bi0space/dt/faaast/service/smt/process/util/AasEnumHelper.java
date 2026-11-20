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

import org.eclipse.digitaltwin.aas4j.v3.dataformat.core.internal.deserialization.EnumDeserializer;
import org.eclipse.digitaltwin.aas4j.v3.dataformat.core.internal.serialization.EnumSerializer;
import org.eclipse.digitaltwin.aas4j.v3.dataformat.core.internal.util.ReflectionHelper;
import org.eclipse.digitaltwin.aas4j.v3.model.DataTypeDefXsd;
import org.eclipse.digitaltwin.aas4j.v3.model.DataTypeIec61360;
import org.eclipse.digitaltwin.aas4j.v3.model.Direction;
import org.eclipse.digitaltwin.aas4j.v3.model.SecurityTypeEnum;
import org.eclipse.digitaltwin.aas4j.v3.model.StateOfEvent;


public class AasEnumHelper {

    private AasEnumHelper() {}


    public static String deserializeEnumName(String name) {
        String temp = name;
        if (temp.startsWith("xs:")) {
            temp = temp.substring(3);
            temp = temp.substring(0, 1).toUpperCase() + temp.substring(1);
        }
        return EnumDeserializer.deserializeEnumName(temp);
    }


    public static String serializeEnumName(Enum value) {
        if (value instanceof DataTypeDefXsd) {
            // only for the DataTypeDefXsd notation
            if (value.equals(DataTypeDefXsd.ANY_URI)) {
                return "xs:anyURI";
            }
            else if (value.equals(DataTypeDefXsd.NON_NEGATIVE_INTEGER)) {
                return "xs:nonNegativeInteger";
            }
            else if (isTimeRelatedValue(value)) {
                String temp = EnumSerializer.serializeEnumName(value.name());
                return "xs:g" + temp.substring(1, 2).toUpperCase() + temp.substring(2);
            }
            else {
                // pattern: 'xs:' + camelCase
                String temp = EnumSerializer.serializeEnumName(value.name());
                return "xs:" + temp.substring(0, 1).toLowerCase() + temp.substring(1);
            }
        }
        else if (value instanceof DataTypeIec61360) {
            return value.name().toUpperCase();
        }
        else if (value instanceof SecurityTypeEnum) {
            return value.name().toUpperCase();
        }
        else if (value instanceof Direction || value instanceof StateOfEvent) {
            return value.name().toLowerCase();
        }
        else if (ReflectionHelper.ENUMS.contains(value.getClass())) {
            return EnumSerializer.serializeEnumName(value.name());
        }
        else {
            return value.name();
        }
    }


    private static boolean isTimeRelatedValue(Enum<?> value) {
        String enumString = EnumSerializer.serializeEnumName(value.name());
        return enumString.startsWith("G");
    }
}

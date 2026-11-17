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
package eu.bi0space.dt.faaast.service.smt.process.converter;

import de.fraunhofer.iosb.ilt.faaast.service.util.StringHelper;
import java.util.Set;
import org.eclipse.digitaltwin.aas4j.v3.dataformat.core.internal.deserialization.EnumDeserializer;
import org.eclipse.digitaltwin.aas4j.v3.dataformat.core.internal.util.ReflectionHelper;
import org.springframework.core.convert.TypeDescriptor;
import org.springframework.core.convert.converter.ConditionalGenericConverter;
import org.springframework.core.convert.converter.GenericConverter.ConvertiblePair;


public class StringToEnumConverter implements ConditionalGenericConverter {

    @Override
    public Set<ConvertiblePair> getConvertibleTypes() {
        return Set.of(new ConvertiblePair(String.class, Enum.class));
    }


    @Override
    public boolean matches(TypeDescriptor source, TypeDescriptor target) {
        return target.getObjectType().isEnum();
    }


    @Override
    public Object convert(Object value, TypeDescriptor source, TypeDescriptor target) {
        if (StringHelper.isBlank((String) value)) {
            return null;
        }
        Class<? extends Enum> enumType = target.getObjectType().asSubclass(Enum.class);
        if (ReflectionHelper.ENUMS.contains(enumType)) {
            return Enum.valueOf(enumType, normalizeAasEnumName(value.toString()));
        }
        return Enum.valueOf((Class) target.getObjectType(), value.toString());
    }


    private static String normalizeAasEnumName(String value) {
        String temp = value;
        if (temp.startsWith("xs:")) {
            temp = temp.substring(3);
            temp = temp.substring(0, 1).toUpperCase() + temp.substring(1);
        }
        return EnumDeserializer.deserializeEnumName(temp);
    }
}

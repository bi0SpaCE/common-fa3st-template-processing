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

import de.fraunhofer.iosb.ilt.faaast.service.model.exception.AmbiguousElementException;
import de.fraunhofer.iosb.ilt.faaast.service.util.EnvironmentHelper;
import eu.bi0space.dt.faaast.service.smt.process.exception.ConversionException;
import java.util.Set;
import org.eclipse.digitaltwin.aas4j.v3.model.Environment;
import org.eclipse.digitaltwin.aas4j.v3.model.Referable;
import org.eclipse.digitaltwin.aas4j.v3.model.Reference;
import org.springframework.core.convert.TypeDescriptor;
import org.springframework.core.convert.converter.ConditionalGenericConverter;
import org.springframework.core.convert.converter.GenericConverter;


public class ReferableToReferenceConverter implements ConditionalGenericConverter {

    private final Environment environment;

    public ReferableToReferenceConverter(Environment environment) {
        this.environment = environment;
    }


    @Override
    public Set<GenericConverter.ConvertiblePair> getConvertibleTypes() {
        return Set.of(new GenericConverter.ConvertiblePair(Referable.class, Reference.class));
    }


    @Override
    public boolean matches(TypeDescriptor source, TypeDescriptor target) {
        return Referable.class.isAssignableFrom(source.getObjectType()) && Reference.class.isAssignableFrom(target.getObjectType());
    }


    @Override
    public Object convert(Object value, TypeDescriptor source, TypeDescriptor target) {
        Referable referable = Referable.class.cast(value);
        try {
            return EnvironmentHelper.asReference(referable, environment);
        }
        catch (AmbiguousElementException e) {
            throw new ConversionException(String.format("unable to cast value from submodel element to reference (idShort: %s)", referable.getIdShort()), e);
        }
    }

}

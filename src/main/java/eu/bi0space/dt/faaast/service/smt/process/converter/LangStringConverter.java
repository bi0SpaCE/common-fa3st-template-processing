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

import eu.bi0space.dt.faaast.service.smt.process.exception.ConversionException;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.eclipse.digitaltwin.aas4j.v3.dataformat.core.internal.util.ReflectionHelper;
import org.eclipse.digitaltwin.aas4j.v3.model.AbstractLangString;
import org.springframework.core.convert.TypeDescriptor;
import org.springframework.core.convert.converter.ConditionalGenericConverter;
import org.springframework.core.convert.converter.GenericConverter.ConvertiblePair;


public class LangStringConverter implements ConditionalGenericConverter {

    private static final Pattern PATTERN = Pattern.compile("^\"?([^\"@]*)\"?@\"?([^\"@]*)\"?$");

    @Override
    public Set<ConvertiblePair> getConvertibleTypes() {
        return Set.of(
                new ConvertiblePair(AbstractLangString.class, AbstractLangString.class),
                new ConvertiblePair(String.class, AbstractLangString.class));
    }


    @Override
    public boolean matches(TypeDescriptor source, TypeDescriptor target) {
        return ReflectionHelper.getDefaultImplementation((Class<? extends AbstractLangString>) target.getObjectType()) != null;
    }


    @Override
    public Object convert(Object value, TypeDescriptor source, TypeDescriptor target) {
        Class<? extends AbstractLangString> targetClass = ReflectionHelper.getDefaultImplementation((Class<? extends AbstractLangString>) target.getObjectType());
        if (value instanceof String string) {
            return fromString(string, targetClass);
        }
        if (value instanceof AbstractLangString langString) {
            return newLangString(langString.getText(), langString.getLanguage(), targetClass);
        }
        throw new ConversionException(String.format("unable to cast value to LangString (value: %s, type: %s)", value, target));
    }


    private <T extends AbstractLangString> T fromString(String value, Class<T> type) {
        Matcher matcher = PATTERN.matcher((String) value);
        if (!matcher.matches()) {
            throw new ConversionException("unable to cast value to LangString (value: " + value + ")");
        }
        return newLangString(matcher.group(1), matcher.group(2), type);
    }


    private static <T extends AbstractLangString> T newLangString(String text, String language, Class<T> type) {
        if (Objects.isNull(type)) {
            throw new ConversionException(String.format("unable to cast value to LangString (text: %s, language: %s, type: %s)", text, language, type));
        }
        try {
            T newInstance = type.newInstance();
            newInstance.setLanguage(language);
            newInstance.setText(text);
            return newInstance;
        }
        catch (InstantiationException | IllegalAccessException e) {
            throw new ConversionException(String.format("unable to cast value to LangString (text: %s, language: %s, type: %s)", text, language, type), e);
        }
    }
}

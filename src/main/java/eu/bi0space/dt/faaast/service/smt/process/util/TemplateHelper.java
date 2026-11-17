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

import de.fraunhofer.iosb.ilt.faaast.service.model.SemanticIdPath;
import de.fraunhofer.iosb.ilt.faaast.service.model.exception.AmbiguousElementException;
import de.fraunhofer.iosb.ilt.faaast.service.model.visitor.AssetAdministrationShellElementWalker;
import de.fraunhofer.iosb.ilt.faaast.service.model.visitor.DefaultAssetAdministrationShellElementVisitor;
import de.fraunhofer.iosb.ilt.faaast.service.util.EnvironmentHelper;
import de.fraunhofer.iosb.ilt.faaast.service.util.ReferenceBuilder;
import de.fraunhofer.iosb.ilt.faaast.service.util.ReferenceHelper;
import de.fraunhofer.iosb.ilt.faaast.service.util.StringHelper;
import eu.bi0space.dt.faaast.service.smt.process.Constants;
import eu.bi0space.dt.faaast.service.smt.process.converter.LangStringConverter;
import eu.bi0space.dt.faaast.service.smt.process.converter.StringToEnumConverter;
import eu.bi0space.dt.faaast.service.smt.process.converter.ReferableToReferenceConverter;
import eu.bi0space.dt.faaast.service.smt.process.exception.TemplateException;
import eu.bi0space.dt.faaast.service.smt.process.model.SensorLink;
import eu.bi0space.dt.faaast.service.smt.process.model.SensorLinkType;
import java.beans.PropertyDescriptor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.apache.commons.beanutils.PropertyUtils;
import org.eclipse.digitaltwin.aas4j.v3.model.Environment;
import org.eclipse.digitaltwin.aas4j.v3.model.Operation;
import org.eclipse.digitaltwin.aas4j.v3.model.Property;
import org.eclipse.digitaltwin.aas4j.v3.model.Qualifiable;
import org.eclipse.digitaltwin.aas4j.v3.model.QualifierKind;
import org.eclipse.digitaltwin.aas4j.v3.model.Reference;
import org.eclipse.digitaltwin.aas4j.v3.model.Submodel;
import org.springframework.beans.BeanWrapper;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.beans.BeansException;
import org.springframework.beans.TypeMismatchException;
import org.springframework.core.ResolvableType;
import org.springframework.core.convert.ConversionFailedException;
import org.springframework.core.convert.support.DefaultConversionService;
import org.springframework.core.convert.support.GenericConversionService;

/**
 * Helper class for working with templates.
 */
public class TemplateHelper {

    private TemplateHelper() {
    }

    /**
     * Creates the reference to the CreateBatchDT operation.
     *
     * @param submodel the submodel
     * @return the reference
     */
    public static Reference getCreateBatchDTOperationReference(Submodel submodel) {
        return ReferenceBuilder.forSubmodel(
                submodel,
                SemanticIdPath.builder()
                        .semanticId(Constants.PROCESS_CREATE_BATCH_DT_SEMANTIC_ID)
                        .build()
                        .resolveUnique(submodel, Operation.class));
    }

    /**
     * Sets the value of object.attribute on any generic object.
     *
     * @param <T> the type of the object
     * @param object the object to modify
     * @param attribute the attribute name to set the value for
     * @param value the value to set
     * @return the updated object
     */
    public static <T> T setValue(T object, String attribute, Object value) {
        return setValue(object, attribute, value, null);
    }

    /**
     * Sets the value of object.attribute on any generic object.
     *
     * @param <T> the type of the object
     * @param object the object to modify
     * @param attribute the attribute name to set the value for
     * @param value the value
     * @param environment environment to create references for submodel
     * elements. Can be null if not needed.
     * @return the updated object
     */
    public static <T> T setValue(T object, String attribute, Object value, Environment environment) {
        try {
            BeanWrapper wrapper = new BeanWrapperImpl(object);
            wrapper.setAutoGrowNestedPaths(true);
            wrapper.setConversionService(newConversionSerice(environment));
            wrapper.setPropertyValue(attribute, value);
        } catch (Exception e) {
            throw new TemplateException(String.format(
                    "failed to set attribute value (attribute: %s, value: %s)",
                    attribute,
                    value),
                    e);
        }
        return object;
    }

    private static GenericConversionService newConversionSerice(Environment environment) {
        GenericConversionService result = new DefaultConversionService();
        result.addConverter(String.class, Reference.class, ReferenceHelper::parse);
        result.addConverter(new ReferableToReferenceConverter(environment));
        result.addConverter(new LangStringConverter());
        result.addConverter(new StringToEnumConverter());
        return result;
    }

    public static ResolvableType getType(Object object, String attributeName) {
        if (object == null || attributeName == null) {
            return ResolvableType.NONE;
        }
        Class<?> clazz = object.getClass();
        PropertyDescriptor propertyDescriptor;
        try {
            propertyDescriptor = PropertyUtils.getPropertyDescriptor(object, attributeName);
        } catch (Exception ignored) {
            return ResolvableType.NONE;
        }
        if (Objects.isNull(propertyDescriptor)) {
            return ResolvableType.NONE;
        }

        Method write = propertyDescriptor.getWriteMethod();
        if (Objects.isNull(write) || write.getParameterCount() != 1) {
            return ResolvableType.NONE;
        }
        return ResolvableType.forMethodParameter(write, 0, clazz);
    }

    /**
     * Finds qualifiers with given semanticId in the root object recursively.
     *
     * @param root the object to search
     * @param semanticIdQualifier the semanticId of the qualifier
     * @return a map of found qualifiable elements together with a list of found
     * qualifiers including their type and value
     */
    private static Map<Qualifiable, Map<String, String>> findQualifiers(Object root, Reference semanticIdQualifier) {
        if (Objects.isNull(root)) {
            return Map.of();
        }
        Map<Qualifiable, Map<String, String>> result = new HashMap<>();
        AssetAdministrationShellElementWalker.builder()
                .visitor(new DefaultAssetAdministrationShellElementVisitor() {
                    @Override
                    public void visit(Qualifiable qualifiable) {
                        if (Objects.isNull(qualifiable) || Objects.isNull(qualifiable.getQualifiers())) {
                            return;
                        }
                        qualifiable.getQualifiers().stream()
                                .filter(Objects::nonNull)
                                .filter(x -> x.getKind() == QualifierKind.VALUE_QUALIFIER)
                                .filter(x -> ReferenceHelper.equals(x.getSemanticId(), semanticIdQualifier))
                                .findFirst()
                                .ifPresent(x -> {
                                    if (!result.containsKey(qualifiable)) {
                                        result.put(qualifiable, new HashMap<>());
                                    }
                                    result.get(qualifiable).put(x.getType(), x.getValue());
                                });
                    }
                })
                .build()
                .walk(root);
        return result;
    }

    /**
     * Finds expression qualifiers in the root object recursively. For each found qualifiable element it returns a map.
     * This map's keys are POJO fields and its values are template expressions.
     *
     * @param root the object to search
     * @return a map of found qualifiable elements together with a list of found
     * qualifiers including their type and value
     */
    public static Map<Qualifiable, Map<String, String>> findExpressionQualifiers(Object root) {
        return findQualifiers(root, Constants.QUALIFIER_TEMPLATE_EXPRESSION_SEMANTIC_ID);
    }

    /**
     * Finds user-provided properties in the root object recursively.
     *
     * @param root the object to search
     * @return a map of found properties together with a list of found
     * qualifiers types
     */
    public static Map<Property, List<String>> findUserProvidedProperties(Object root) {
        return findQualifiers(root, Constants.QUALIFIER_TEMPLATE_USER_PROVIDED_SEMANTIC_ID).entrySet().stream()
                .filter(x -> x.getKey() instanceof Property)
                .collect(Collectors.toMap(
                        x -> (Property) x.getKey(),
                        x -> new ArrayList<>(x.getValue().values())));
    }

    /**
     * Finds sensor-provided properties in the root object recursively.
     *
     * @param root the object to search
     * @return a map of references to the found properties together with a list
     * of information how they are linked to sensors
     */
    public static Map<Reference, List<SensorLink>> findSensorProvidedProperties(Object root) {
        return findQualifiers(root, Constants.QUALIFIER_TEMPLATE_SENSOR_PROVIDED_SEMANTIC_ID).entrySet().stream()
                .filter(x -> Property.class.isInstance(x.getKey()))
                .collect(Collectors.toMap(
                        x -> {
                            try {
                                return EnvironmentHelper.asReference((Property) x.getKey(), root);
                            } catch (AmbiguousElementException e) {
                                throw new TemplateException(String.format("failed to determine reference for property (idShort: %s)", ((Property) x.getKey()).getIdShort()), e);
                            }
                        },
                        x -> x.getValue().entrySet().stream()
                                .map(y -> {
                                    if (StringHelper.isBlank(y.getValue())) {
                                        throw new TemplateException("sensor qualifier must have non-empty value");
                                    }
                                    String[] identifiers = y.getValue().split(Constants.SENSOR_ID_PROPERTY_SEPERATOR);
                                    if (identifiers.length != 2) {
                                        throw new TemplateException(
                                                String.format("sensor qualifier value must follow the format [sensorId]:[propertyName] (actual: %s)", y.getValue()));
                                    }
                                    return new SensorLink(SensorLinkType.fromString(y.getKey()), identifiers[0], identifiers[1]);
                                })
                                .toList()));
    }

}

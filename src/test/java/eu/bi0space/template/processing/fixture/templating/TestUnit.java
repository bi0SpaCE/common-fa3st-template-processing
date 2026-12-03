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
package eu.bi0space.template.processing.fixture.templating;

import eu.bi0space.template.processing.fixture.aas.AasFixture;
import eu.bi0space.template.processing.fixture.helper.ExpressionHelper;
import java.util.function.Function;
import org.eclipse.digitaltwin.aas4j.v3.model.Referable;
import org.eclipse.digitaltwin.aas4j.v3.model.Submodel;
import org.eclipse.digitaltwin.aas4j.v3.model.SubmodelElement;


/**
 * A submodel element with an attached template expression together with the expectation for the corresponding
 * element in the instantiated DPP.
 */
public record TestUnit(SubmodelElement submodelElement, String expression, Function<Submodel, Object> expectedResultAccessor, String targetField,
        Function<Referable, Object> targetAccessor,
        String resultIdShort) {

    private static final String FIELD_ID_SHORT = "idShort";

    /**
     * A property whose idShort is set by the expression, i.e. the element gets renamed when instantiating the DPP.
     *
     * @param expression the template expression
     * @param resultIdShort the idShort the expression evaluates to
     * @return the test unit
     */
    public static TestUnit renamingProperty(String expression, String resultIdShort) {
        return new TestUnit(
                ExpressionHelper.expression(AasFixture.randomIdShort(), FIELD_ID_SHORT, expression),
                expression,
                submodel -> resultIdShort,
                FIELD_ID_SHORT,
                Referable::getIdShort,
                resultIdShort);
    }


    /**
     * A submodel element list that is filled by the expression.
     *
     * @param expression the template expression
     * @param expectedResult the expected result of evaluating the expression
     * @param targetField the target field the expression result is written to
     * @param targetAccessor extracts the actual result from the element under test
     * @param idShort the idShort of the element under test
     * @return the test unit
     */
    public static TestUnit submodelElementList(String expression, String expectedResult, String targetField,
            Function<Referable, Object> targetAccessor,
            String idShort) {
        return new TestUnit(ExpressionHelper.expressionAsList(idShort, targetField, expression), expression, submodel -> expectedResult, targetField, targetAccessor, idShort);
    }


    /**
     * A property that is filled by the expression.
     *
     * @param expression the template expression
     * @param expectedResult the expected result of evaluating the expression
     * @param targetField the target field the expression result is written to
     * @param targetAccessor extracts the actual result from the element under test
     * @return the test unit
     */
    public static TestUnit property(String expression, String expectedResult, String targetField, Function<Referable, Object> targetAccessor) {
        return property(expression, (submodel -> expectedResult), targetField, targetAccessor, AasFixture.randomIdShort());
    }


    /**
     * A property that is filled by the expression.
     *
     * @param expression the template expression
     * @param expectedResultAccessor extracts the expected result from the submodel under test
     * @param targetField the target field the expression result is written to
     * @param targetAccessor extracts the actual result from the element under test
     * @return the test unit
     */
    public static TestUnit property(String expression, Function<Submodel, Object> expectedResultAccessor, String targetField, Function<Referable, Object> targetAccessor) {
        return property(expression, expectedResultAccessor, targetField, targetAccessor, AasFixture.randomIdShort());
    }


    /**
     * A property that is filled by the expression.
     *
     * @param expression the template expression
     * @param expectedResultAccessor extracts the expected result from the submodel under test
     * @param targetField the target field the expression result is written to
     * @param targetAccessor extracts the actual result from the element under test
     * @param idShort the idShort of the element under test
     * @return the test unit
     */
    public static TestUnit property(String expression, Function<Submodel, Object> expectedResultAccessor, String targetField, Function<Referable, Object> targetAccessor,
            String idShort) {
        return new TestUnit(ExpressionHelper.expression(idShort, targetField, expression), expression, expectedResultAccessor, targetField, targetAccessor, idShort);
    }
}

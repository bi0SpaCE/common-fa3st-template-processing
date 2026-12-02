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
package eu.bi0space.template.processing.fixture.templating;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import org.eclipse.digitaltwin.aas4j.v3.model.Submodel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


/**
 * Assertions on instantiated templates: that all template expressions were evaluated as expected.
 */
public final class TemplatingAssertions {

    private static final Logger LOGGER = LoggerFactory.getLogger(TemplatingAssertions.class);

    private TemplatingAssertions() {

    }


    /**
     * Verifies that the given submodel matches the expectation of every test unit.
     *
     * @param submodel the instantiated submodel to verify
     * @param tests the test units the submodel was built from
     */
    public static void assertExpressionResults(Submodel submodel, List<TestUnit> tests) {
        tests.forEach(test -> assertExpressionResult(submodel, test));
    }


    /**
     * Verifies that the given submodel matches the expectation of the test unit.
     *
     * @param submodel the instantiated submodel to verify
     * @param test the test unit the submodel was built from
     * @throws NoSuchElementException if the element under test is not present in the submodel
     */
    public static void assertExpressionResult(Submodel submodel, TestUnit test) {
        Object expectedResult = test.expectedResultAccessor().apply(submodel);
        LOGGER.info("evaluating {}. should be: {}", test.expression(), expectedResult);
        assertEquals(expectedResult, submodel.getSubmodelElements().stream()
                .filter(elem -> Objects.equals(elem.getIdShort(), test.resultIdShort()))
                .map(test.targetAccessor())
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException(String.format(
                        "No result present (idShort: %s, expression: %s, expectedResult: %s)",
                        test.resultIdShort(),
                        test.expression(),
                        expectedResult))));
    }


    /**
     * Verifies that a persisted submodel carries the id computed from an identifier expression.
     *
     * @param persistedSubmodels the persisted submodels to look in
     * @param expectedId the id the identifier expression evaluates to
     */
    public static void assertIdOperation(List<Submodel> persistedSubmodels, String expectedId) {
        assertTrue(persistedSubmodels.stream()
                .anyMatch(x -> Objects.equals(expectedId, x.getId())));
    }
}

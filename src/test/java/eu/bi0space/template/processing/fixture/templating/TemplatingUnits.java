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

import de.fraunhofer.iosb.ilt.faaast.service.util.DeepCopyHelper;
import eu.bi0space.template.processing.Constants;
import eu.bi0space.template.processing.fixture.aas.AasFixture;
import eu.bi0space.template.processing.fixture.aas.AasTemplates;
import eu.bi0space.template.processing.fixture.helper.ExpressionHelper;
import java.util.List;
import java.util.Map;
import org.eclipse.digitaltwin.aas4j.v3.model.DataTypeDefXsd;
import org.eclipse.digitaltwin.aas4j.v3.model.Property;
import org.eclipse.digitaltwin.aas4j.v3.model.Referable;
import org.eclipse.digitaltwin.aas4j.v3.model.Submodel;
import org.eclipse.digitaltwin.aas4j.v3.model.SubmodelElementCollection;
import org.eclipse.digitaltwin.aas4j.v3.model.SubmodelElementList;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultProperty;


/**
 * Templating test units: a plain expression, a renaming expression, retrieving data from process services (the time
 * series of a DCOF sensor), retrieving data from the batch (referencing the batch's metadata) and retrieving data
 * from the DPP itself (referencing one of the DPP template's own elements).
 */
public final class TemplatingUnits {

    private static final String TIME_SERIES_ID_SHORT = "TimeSeries";
    private static final String DPP_OWN_PROPERTY_ID_SHORT = "EconomicOperator";
    private static final String DPP_OWN_PROPERTY_VALUE = "ACME Corp";

    private TemplatingUnits() {

    }


    /**
     * The canonical templating test units.
     *
     * @param sensorId the id of the sensor the process data is collected for
     * @param propertyName the name of the property within the sensor
     * @param sensorMeasurement the measurement the sensor's time series contains
     * @param batchSubmodel the batch submodel the DPP is created for
     * @return the templating test units
     */
    public static List<TestUnit> templatingTestCases(String sensorId, String propertyName, double sensorMeasurement, Submodel batchSubmodel) {
        String batchStartReplacementIdShort = AasFixture.randomIdShort();
        return List.of(
                TestUnit.property("41.0 + 1", "42.0", "value", ref -> ((Property) ref).getValue()),
                TestUnit.renamingProperty("CONCAT('fourtytwo','-','hello')", "fourtytwo-hello"),
                TestUnit.submodelElementList(
                        ExpressionHelper.serviceCall(Constants.SERVICE_SENSOR_ID_SHORT, Map.of("id", sensorId, "property", propertyName)),
                        Double.toString(sensorMeasurement),
                        Constants.THIS,
                        TemplatingUnits::lastTimeSeriesValue,
                        TIME_SERIES_ID_SHORT),
                TestUnit.property(
                        String.format("MAX(%s)", ExpressionHelper.serviceCall(Constants.SERVICE_SENSOR_ID_SHORT, Map.of("id", sensorId, "property", propertyName))),
                        Double.toString(sensorMeasurement),
                        "value",
                        x -> ((Property) x).getValue()),
                TestUnit.property(
                        ExpressionHelper.reference("batch", List.of(Constants.BATCH_START_ID_SHORT)),
                        ignored -> batchStartPropertyAsReplaced(batchSubmodel, batchStartReplacementIdShort),
                        Constants.THIS,
                        x -> x,
                        batchStartReplacementIdShort),
                TestUnit.property(
                        ExpressionHelper.reference("this", List.of(DPP_OWN_PROPERTY_ID_SHORT), "value"),
                        DPP_OWN_PROPERTY_VALUE,
                        "value",
                        x -> ((Property) x).getValue()));
    }


    /**
     * The own property of the DPP that the {@code ${this:...}} test unit references. The DPP template under test has
     * to contain it for the test units of {@link #templatingTestCases(String, String, double, Submodel)} to resolve.
     *
     * @return the property of the DPP template to retrieve from
     */
    public static Property dppOwnProperty() {
        return new DefaultProperty.Builder()
                .idShort(DPP_OWN_PROPERTY_ID_SHORT)
                .valueType(DataTypeDefXsd.STRING)
                .value(DPP_OWN_PROPERTY_VALUE)
                .build();
    }


    /**
     * The batch's Start property as instantiated by the {@code ${batch:Start}} test unit: a copy of the batch's Start
     * property that carries the idShort of the replaced template element ($this-replacement keeps the idShort of the
     * element it replaces).
     *
     * @param batchSubmodel the batch submodel to copy the Start property from
     * @param replacementIdShort the idShort of the element the test unit replaces
     * @return the expected instantiated property
     */
    private static Property batchStartPropertyAsReplaced(Submodel batchSubmodel, String replacementIdShort) {
        Property start = DeepCopyHelper.deepCopy(AasTemplates.propertyByIdShort(batchSubmodel, Constants.BATCH_START_ID_SHORT));
        start.setIdShort(replacementIdShort);
        return start;
    }


    private static String lastTimeSeriesValue(Referable timeSeries) {
        var measurement = (SubmodelElementCollection) ((SubmodelElementList) timeSeries).getValue().getFirst();
        return ((Property) measurement.getValue().getLast()).getValue();
    }
}

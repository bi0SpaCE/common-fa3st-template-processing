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
package eu.bi0space.template.processing.fixture.aas;

import de.fraunhofer.iosb.ilt.faaast.service.dataformat.EnvironmentSerializationManager;
import de.fraunhofer.iosb.ilt.faaast.service.dataformat.SerializationException;
import de.fraunhofer.iosb.ilt.faaast.service.model.serialization.DataFormat;
import de.fraunhofer.iosb.ilt.faaast.service.util.ReferenceBuilder;
import eu.bi0space.template.processing.Constants;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.NoSuchElementException;
import java.util.Objects;
import org.eclipse.digitaltwin.aas4j.v3.model.AssetAdministrationShell;
import org.eclipse.digitaltwin.aas4j.v3.model.AssetKind;
import org.eclipse.digitaltwin.aas4j.v3.model.Environment;
import org.eclipse.digitaltwin.aas4j.v3.model.Property;
import org.eclipse.digitaltwin.aas4j.v3.model.Submodel;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultAssetAdministrationShell;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultAssetInformation;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultSubmodel;


/**
 * Building blocks for AAS environments used as templates, as batch submodels and as expectations for instantiated
 * templates.
 */
public final class AasTemplates {

    public static final String ADDITIONAL_SUBMODEL_ID = "changeme";
    public static final String ADDITIONAL_SUBMODEL_ID_EXPRESSION = "CONCAT('4', '2')";
    public static final String ADDITIONAL_SUBMODEL_EXPECTED_ID = "42";

    private AasTemplates() {

    }


    /**
     * A batch submodel with the batch metadata (Start, End, OutputAmount, OutputUnit) already filled in, i.e. the
     * state the batch submodel is in after the process's CreateBatchDT operation has created the batch.
     *
     * @param batchStart the start of the batch
     * @param batchEnd the end of the batch
     * @param outputAmount the output amount of the batch
     * @param outputUnit the output unit of the batch
     * @return the batch submodel
     */
    public static Submodel batchWith(Instant batchStart, Instant batchEnd, double outputAmount, String outputUnit) {
        Submodel batchDT = BatchDT.batchDTTemplateBuilder().build();
        propertyByIdShort(batchDT, Constants.BATCH_START_ID_SHORT).setValue(toIso(batchStart));
        propertyByIdShort(batchDT, Constants.BATCH_END_ID_SHORT).setValue(toIso(batchEnd));
        propertyByIdShort(batchDT, Constants.BATCH_OUTPUT_AMOUNT_ID_SHORT).setValue(Double.toString(outputAmount));
        propertyByIdShort(batchDT, Constants.BATCH_OUTPUT_UNIT_ID_SHORT).setValue(outputUnit);
        return batchDT;
    }


    /**
     * A submodel whose id is not fixed but computed from an identifier expression qualifier when instantiating the
     * template.
     *
     * @return the submodel
     */
    public static Submodel submodelWithIdentifierExpression() {
        return BatchDT.attachQualifier(
                new DefaultSubmodel.Builder().id(ADDITIONAL_SUBMODEL_ID).build(),
                Constants.FIELD_IDENTIFIABLE_ID,
                ADDITIONAL_SUBMODEL_ID_EXPRESSION);
    }


    /**
     * An AAS with asset information that holds references to the given submodels - in contrast to
     * {@link BatchDT#holderFor(Submodel...)} it can be POSTed to a real FA³ST service.
     *
     * @param submodels the submodels the AAS holds
     * @return the AAS
     */
    public static AssetAdministrationShell holderFor(Submodel... submodels) {
        return new DefaultAssetAdministrationShell.Builder()
                .id(AasFixture.randomIdShort())
                .assetInformation(new DefaultAssetInformation.Builder()
                        .assetKind(AssetKind.INSTANCE)
                        .build())
                .submodels(new ArrayList<>(Arrays.stream(submodels)
                        .map(x -> ReferenceBuilder.forSubmodel(x.getId()))
                        .toList()))
                .build();
    }


    /**
     * Serializes the given environment in the data format used for the template blobs.
     *
     * @param environment the environment to serialize
     * @return the serialized environment
     * @throws SerializationException if serializing fails
     */
    public static byte[] serializeEnvironment(Environment environment) throws SerializationException {
        return EnvironmentSerializationManager.serializerFor(DataFormat.AASX).write(environment);
    }


    /**
     * The property with the given idShort contained in the submodel.
     *
     * @param submodel the submodel to look in
     * @param propertyIdShort the idShort of the property
     * @return the property
     * @throws NoSuchElementException if no such property is present
     */
    public static Property propertyByIdShort(Submodel submodel, String propertyIdShort) {
        return submodel.getSubmodelElements().stream()
                .filter(x -> Objects.equals(x.getIdShort(), propertyIdShort))
                .map(Property.class::cast)
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException(String.format("no property '%s' present", propertyIdShort)));
    }


    /**
     * Formats the given instant as ISO-8601 string.
     *
     * @param instant the instant to format
     * @return the ISO-8601 representation of the instant
     */
    public static String toIso(Instant instant) {
        return DateTimeFormatter.ISO_INSTANT.format(instant);
    }
}

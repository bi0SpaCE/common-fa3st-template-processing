package eu.bi0space.dt.faaast.service.smt.process.fixture.aas;

import de.fraunhofer.iosb.ilt.faaast.service.dataformat.EnvironmentSerializationManager;
import de.fraunhofer.iosb.ilt.faaast.service.dataformat.SerializationException;
import de.fraunhofer.iosb.ilt.faaast.service.model.serialization.DataFormat;
import de.fraunhofer.iosb.ilt.faaast.service.util.ReferenceBuilder;
import eu.bi0space.dt.faaast.service.smt.process.Constants;
import org.eclipse.digitaltwin.aas4j.v3.model.AssetAdministrationShell;
import org.eclipse.digitaltwin.aas4j.v3.model.Qualifiable;
import org.eclipse.digitaltwin.aas4j.v3.model.Qualifier;
import org.eclipse.digitaltwin.aas4j.v3.model.QualifierKind;
import org.eclipse.digitaltwin.aas4j.v3.model.Submodel;
import org.eclipse.digitaltwin.aas4j.v3.model.SubmodelElement;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultAssetAdministrationShell;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultBlob;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultEnvironment;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultProperty;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultQualifier;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultSubmodel;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static eu.bi0space.dt.faaast.service.smt.process.Constants.BATCH_END_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.BATCH_OUTPUT_AMOUNT_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.BATCH_OUTPUT_UNIT_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.BATCH_START_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.FIELD_IDENTIFIABLE_ID;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.SMT_BATCH_SEMANTIC_ID;
import static java.util.Optional.ofNullable;


public class BatchDT extends AasFixture {

    private static final String ID_PLACEHOLDER = "${id}";

    public static byte[] batchDTTemplate() throws SerializationException {
        Submodel batchDT = new DefaultSubmodel.Builder()
                .id(uuid())
                .semanticId(SMT_BATCH_SEMANTIC_ID)
                .description(englishLangString("My test batch DT"))
                .submodelElements(emptyProperty(BATCH_START_ID_SHORT))
                .submodelElements(emptyProperty(BATCH_END_ID_SHORT))
                .submodelElements(emptyProperty(BATCH_OUTPUT_AMOUNT_ID_SHORT))
                .submodelElements(emptyProperty(BATCH_OUTPUT_UNIT_ID_SHORT))
                .submodelElements(property("testIdSubstitution", ID_PLACEHOLDER))
                .submodelElements(new DefaultBlob.Builder().idShort(String.format("test%s", ID_PLACEHOLDER)).build())
                // TODO register sensor "123" as DCOF stub
                .submodelElements(attachQualifier(emptyProperty("testValueExpression"), "value", "${service:Sensor(\"123\"):data"))
                .submodelElements(attachQualifier(emptyProperty("testIdShortExpression"), "idShort", "${service:Sensor():data"))
                .submodelElements(attachQualifier(emptyProperty("test$thisExpression"), Constants.THIS, "${service:Sensor():data"))
                .build();
        Submodel additionalSubmodel = attachQualifier(new DefaultSubmodel.Builder().build(), FIELD_IDENTIFIABLE_ID, "CONCAT(\"4\", \"2\")");

        return serialize(batchDT, additionalSubmodel);
    }

    private static <T extends Qualifiable> T attachQualifier(T qualifiable, String type, String value) {
        List<Qualifier> qualifiers = ofNullable(qualifiable.getQualifiers()).orElse(new ArrayList<>());
        qualifiers.add(new DefaultQualifier.Builder()
                .kind(QualifierKind.TEMPLATE_QUALIFIER)
                .type(type)
                .value(value)
                .build());
        qualifiable.setQualifiers(qualifiers);

        return qualifiable;
    }

    private static SubmodelElement emptyProperty(String idShort) {
        return property(idShort, null);
    }

    private static SubmodelElement property(String idShort, String value) {
        return new DefaultProperty.Builder().idShort(idShort).value(value).build();
    }

    private static byte[] serialize(Submodel... toSerialize) throws SerializationException {
        return EnvironmentSerializationManager
                .serializerFor(DataFormat.AASX)
                .write(new DefaultEnvironment.Builder()
                        .assetAdministrationShells(holderFor(toSerialize))
                        .submodels(Arrays.stream(toSerialize).toList())
                        .build());
    }

    private static AssetAdministrationShell holderFor(Submodel... submodel) {
        return new DefaultAssetAdministrationShell.Builder()
                .id(uuid())
                .submodels(Arrays.stream(submodel).toList().stream().map(ReferenceBuilder::forSubmodel).toList())
                .build();
    }
}

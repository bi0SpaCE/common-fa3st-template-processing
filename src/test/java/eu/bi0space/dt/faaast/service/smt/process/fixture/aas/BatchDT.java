package eu.bi0space.dt.faaast.service.smt.process.fixture.aas;

import de.fraunhofer.iosb.ilt.faaast.service.dataformat.EnvironmentSerializationManager;
import de.fraunhofer.iosb.ilt.faaast.service.dataformat.SerializationException;
import de.fraunhofer.iosb.ilt.faaast.service.model.serialization.DataFormat;
import de.fraunhofer.iosb.ilt.faaast.service.util.ReferenceBuilder;
import eu.bi0space.dt.faaast.service.smt.process.Constants;
import org.eclipse.digitaltwin.aas4j.v3.model.AssetAdministrationShell;
import org.eclipse.digitaltwin.aas4j.v3.model.DataTypeDefXsd;
import org.eclipse.digitaltwin.aas4j.v3.model.OperationVariable;
import org.eclipse.digitaltwin.aas4j.v3.model.Qualifiable;
import org.eclipse.digitaltwin.aas4j.v3.model.Qualifier;
import org.eclipse.digitaltwin.aas4j.v3.model.QualifierKind;
import org.eclipse.digitaltwin.aas4j.v3.model.Submodel;
import org.eclipse.digitaltwin.aas4j.v3.model.SubmodelElement;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultAssetAdministrationShell;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultBlob;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultEnvironment;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultOperationVariable;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultQualifier;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultSubmodel;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static eu.bi0space.dt.faaast.service.smt.process.Constants.BATCH_END_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.BATCH_OUTPUT_AMOUNT_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.BATCH_OUTPUT_UNIT_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.BATCH_START_ID_SHORT;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.FIELD_IDENTIFIABLE_ID;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.SMT_BATCH_SEMANTIC_ID;
import static java.util.Optional.ofNullable;


public class BatchDT extends AasFixture {

    private static final String ID_PLACEHOLDER = "${id}";

    public static byte[] batchDTTemplate(SubmodelElement... additionalElements) throws SerializationException {
        DefaultSubmodel.Builder batchDTBuilder = new DefaultSubmodel.Builder()
                .id(uuid())
                .semanticId(SMT_BATCH_SEMANTIC_ID)
                .description(englishLangString("My test batch DT"))
                .submodelElements(emptyProperty(BATCH_START_ID_SHORT))
                .submodelElements(emptyProperty(BATCH_END_ID_SHORT))
                .submodelElements(emptyProperty(BATCH_OUTPUT_AMOUNT_ID_SHORT))
                .submodelElements(emptyProperty(BATCH_OUTPUT_UNIT_ID_SHORT));

        Arrays.stream(additionalElements).toList().forEach(batchDTBuilder::submodelElements);

        Submodel additionalSubmodel = attachQualifier(new DefaultSubmodel.Builder().id("changeme").build(), FIELD_IDENTIFIABLE_ID, "CONCAT('4', '2')");

        return serialize(batchDTBuilder.build(), additionalSubmodel);
    }

    public static OperationVariable[] createBatchInputs(String batchId, Instant start, Instant end, Double amount, String unit) {
        return new OperationVariable[] {
                operationVariable(property(Constants.PROCESS_CREATE_BATCH_DT_BATCH_ID_ID_SHORT, batchId, DataTypeDefXsd.STRING)),
                operationVariable(property(Constants.PROCESS_CREATE_BATCH_DT_START_ID_SHORT, DateTimeFormatter.ISO_INSTANT.format(start), DataTypeDefXsd.DATE_TIME)),
                operationVariable(property(Constants.PROCESS_CREATE_BATCH_DT_END_ID_SHORT, DateTimeFormatter.ISO_INSTANT.format(end), DataTypeDefXsd.DATE_TIME)),
                operationVariable(property(Constants.PROCESS_CREATE_BATCH_DT_OUTPUT_AMOUNT_ID_SHORT, String.valueOf(amount), DataTypeDefXsd.DOUBLE)),
                operationVariable(property(Constants.PROCESS_CREATE_BATCH_DT_OUTPUT_UNIT_ID_SHORT, unit, DataTypeDefXsd.STRING))
        };
    }

    private static String serviceCall(String serviceName, Map<String, String> arguments, List<String> idShortPath, String attribute) {
        String argumentsParsed = String.join(",", arguments.entrySet().stream().map(entry -> String.format("%s='%s'", entry.getKey(), entry.getValue())).toList());
        return String.format("${service:%s(%s):%s%s}", serviceName, argumentsParsed, String.join(".", idShortPath), ofNullable(attribute).map("#"::concat).orElse(""));
    }

    private static OperationVariable operationVariable(SubmodelElement submodelElement) {
        return new DefaultOperationVariable.Builder().value(submodelElement).build();
    }

    private static <T extends Qualifiable> T attachQualifier(T qualifiable, String type, String value) {
        List<Qualifier> qualifiers = ofNullable(qualifiable.getQualifiers()).orElse(new ArrayList<>());
        qualifiers.add(new DefaultQualifier.Builder()
                .semanticId(Constants.QUALIFIER_TEMPLATE_EXPRESSION_SEMANTIC_ID)
                .kind(QualifierKind.VALUE_QUALIFIER)
                .type(type)
                .value(value)
                .build());
        qualifiable.setQualifiers(qualifiers);

        return qualifiable;
    }

    public static AssetAdministrationShell holderFor(Submodel... submodel) {
        return new DefaultAssetAdministrationShell.Builder()
                .id(uuid())
                .submodels(new ArrayList<>(Arrays.stream(submodel).toList().stream().map(ReferenceBuilder::forSubmodel).toList()))
                .build();
    }

    private static byte[] serialize(Submodel... toSerialize) throws SerializationException {
        return EnvironmentSerializationManager
                .serializerFor(DataFormat.AASX)
                .write(new DefaultEnvironment.Builder()
                        .assetAdministrationShells(holderFor(toSerialize))
                        .submodels(Arrays.stream(toSerialize).toList())
                        .build());
    }
}

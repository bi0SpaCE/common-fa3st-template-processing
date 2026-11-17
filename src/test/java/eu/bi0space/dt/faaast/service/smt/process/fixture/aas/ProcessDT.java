package eu.bi0space.dt.faaast.service.smt.process.fixture.aas;

import org.eclipse.digitaltwin.aas4j.v3.model.Blob;
import org.eclipse.digitaltwin.aas4j.v3.model.Reference;
import org.eclipse.digitaltwin.aas4j.v3.model.Submodel;
import org.eclipse.digitaltwin.aas4j.v3.model.SubmodelElement;
import org.eclipse.digitaltwin.aas4j.v3.model.SubmodelElementCollection;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultBlob;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultSubmodel;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultSubmodelElementCollection;

import java.util.Arrays;

import static eu.bi0space.dt.faaast.service.smt.process.Constants.PROCESS_BATCH_DT_TEMPLATE_SEMANTIC_ID;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.PROCESS_DPP_TEMPLATE_SEMANTIC_ID;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.PROCESS_SERVICES_SEMANTIC_ID;
import static eu.bi0space.dt.faaast.service.smt.process.Constants.SMT_PROCESS_SEMANTIC_ID;


public class ProcessDT extends AasFixture {

    public static Submodel processDT(byte[] batchTemplate, byte[] dppTemplate) {
        return new DefaultSubmodel.Builder()
                .id(uuid())
                .semanticId(SMT_PROCESS_SEMANTIC_ID)
                .description(englishLangString("My test process DT"))
                .submodelElements(template(PROCESS_BATCH_DT_TEMPLATE_SEMANTIC_ID, batchTemplate))
                .submodelElements(template(PROCESS_DPP_TEMPLATE_SEMANTIC_ID, dppTemplate))
                .submodelElements(template(PROCESS_DPP_TEMPLATE_SEMANTIC_ID, dppTemplate))
                .submodelElements(services())
                .build();
    }

    private static Blob template(Reference semanticId, byte[] value) {
        return new DefaultBlob.Builder()
                .semanticId(semanticId)
                .value(value)
                .build();
    }

    private static SubmodelElementCollection services(SubmodelElement... services) {
        return new DefaultSubmodelElementCollection.Builder().idShort(uuid()).semanticId(PROCESS_SERVICES_SEMANTIC_ID).value(Arrays.stream(services).toList()).build();
    }
}

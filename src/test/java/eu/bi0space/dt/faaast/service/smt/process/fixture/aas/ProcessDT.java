package eu.bi0space.dt.faaast.service.smt.process.fixture.aas;

import com.google.common.net.MediaType;
import de.fraunhofer.iosb.ilt.faaast.service.model.serialization.DataFormat;
import eu.bi0space.dt.faaast.service.smt.process.Constants;
import org.eclipse.digitaltwin.aas4j.v3.model.Blob;
import org.eclipse.digitaltwin.aas4j.v3.model.Reference;
import org.eclipse.digitaltwin.aas4j.v3.model.Submodel;
import org.eclipse.digitaltwin.aas4j.v3.model.SubmodelElementCollection;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultBlob;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultSubmodel;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultSubmodelElementCollection;

import java.util.Arrays;


public class ProcessDT extends AasFixture {

    public static Submodel processDT(byte[] batchTemplate, byte[] dppTemplate) {
        return new DefaultSubmodel.Builder()
                .id(uuid())
                .semanticId(Constants.SMT_PROCESS_SEMANTIC_ID)
                .description(englishLangString("My test process DT"))
                .submodelElements(template(Constants.PROCESS_BATCH_DT_TEMPLATE_SEMANTIC_ID, batchTemplate))
                .submodelElements(template(Constants.PROCESS_DPP_TEMPLATE_SEMANTIC_ID, dppTemplate))
                .submodelElements(services(Constants.PROCESS_CREATE_BATCH_DT_ID_SHORT, Constants.PROCESS_SCES_OPERATION_ID_SHORT))
                .build();
    }

    private static Blob template(Reference semanticId, byte[] value) {
        return new DefaultBlob.Builder()
                .idShort(uuid())
                .semanticId(semanticId)
                .contentType(DataFormat.AASX.getContentType().toString())
                .value(value)
                .build();
    }

    private static SubmodelElementCollection services(String... serviceIdShorts) {
        return new DefaultSubmodelElementCollection.Builder()
                .idShort(uuid())
                .semanticId(Constants.PROCESS_SERVICES_SEMANTIC_ID)
                .value(Arrays.stream(serviceIdShorts)
                        .map(AasFixture::emptyOperation)
                        .toList())
                .build();
    }
}

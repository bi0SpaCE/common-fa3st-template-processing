package eu.bi0space.dt.faaast.service.smt.process.fixture.aas;

import org.eclipse.digitaltwin.aas4j.v3.model.DataTypeDefXsd;
import org.eclipse.digitaltwin.aas4j.v3.model.LangStringTextType;
import org.eclipse.digitaltwin.aas4j.v3.model.SubmodelElement;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultLangStringTextType;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultOperation;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultProperty;

import java.util.UUID;


public class AasFixture {

    protected static LangStringTextType englishLangString(String text) {
        return new DefaultLangStringTextType.Builder().text(text).language("en").build();
    }

    public static String randomIdShort() {
        // Append character to make it valid id short
        return "a" + UUID.randomUUID().toString().replace("-", "_");
    }

    protected static SubmodelElement emptyProperty(String idShort) {
        return property(idShort, null);
    }

    protected static SubmodelElement emptyOperation(String idShort) {
        return new DefaultOperation.Builder().idShort(idShort).build();
    }

    protected static SubmodelElement property(String idShort, String value) {
        return new DefaultProperty.Builder().idShort(idShort).value(value).build();
    }

    protected static SubmodelElement property(String idShort, String value, DataTypeDefXsd valueType) {
        return new DefaultProperty.Builder().idShort(idShort).value(value).valueType(valueType).build();
    }

}

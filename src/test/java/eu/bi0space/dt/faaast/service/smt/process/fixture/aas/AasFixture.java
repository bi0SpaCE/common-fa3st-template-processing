package eu.bi0space.dt.faaast.service.smt.process.fixture.aas;

import org.eclipse.digitaltwin.aas4j.v3.model.LangStringTextType;
import org.eclipse.digitaltwin.aas4j.v3.model.SubmodelElement;
import org.eclipse.digitaltwin.aas4j.v3.model.SubmodelElementCollection;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultLangStringTextType;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultProperty;

import java.util.UUID;


public class AasFixture {

    protected static LangStringTextType englishLangString(String text) {
        return new DefaultLangStringTextType.Builder().text(text).language("en").build();
    }

    protected static String uuid() {
        return UUID.randomUUID().toString();
    }
}

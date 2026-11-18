package eu.bi0space.dt.faaast.service.smt.process.helper;

import eu.bi0space.dt.faaast.service.smt.process.Constants;
import org.eclipse.digitaltwin.aas4j.v3.model.Qualifiable;
import org.eclipse.digitaltwin.aas4j.v3.model.Qualifier;
import org.eclipse.digitaltwin.aas4j.v3.model.QualifierKind;
import org.eclipse.digitaltwin.aas4j.v3.model.SubmodelElement;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultProperty;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultQualifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static java.util.Optional.ofNullable;


public class ExpressionHelper {

    private ExpressionHelper() {

    }

    /**
     * Create a property and wrap it in a service call.
     * @param idShort idShort of the property to create and wrap
     * @param targetField Where the service response should be stored
     * @param serviceName Name of service
     * @param arguments Arguments to service
     * @param idShortPath IdShortPath of service result
     * @param attribute Attribute of service result's idShortPath (optional)
     * @return Wrapped submodelElement
     */
    public static SubmodelElement serviceCall(String idShort, String targetField, String serviceName, Map<String, String> arguments, List<String> idShortPath,
                                                      String attribute) {
        return serviceCall(new DefaultProperty.Builder().idShort(idShort).build(), targetField, serviceName, arguments, idShortPath, attribute);
    }

    /**
     * Wrap a submodelElement with a service call.
     * @param element The element to wrap
     * @param targetField Where the service response should be stored
     * @param serviceName Name of service
     * @param arguments Arguments to service
     * @param idShortPath IdShortPath of service result
     * @param attribute Attribute of service result's idShortPath (optional)
     * @return Wrapped submodelElement
     */
    public static SubmodelElement serviceCall(SubmodelElement element, String targetField, String serviceName, Map<String, String> arguments, List<String> idShortPath,
                                              String attribute) {
        String argumentsParsed = String.join(",", arguments.entrySet().stream().map(entry -> String.format("%s='%s'", entry.getKey(), entry.getValue())).toList());
        String expression = String.format("${service:%s(%s):%s%s}", serviceName, argumentsParsed, String.join(".", idShortPath), ofNullable(attribute).map("#"::concat).orElse(
                ""));

        return attachQualifier(element, targetField, expression);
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
}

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
package eu.bi0space.template.processing.fixture.faaast;

import de.fraunhofer.iosb.ilt.faaast.service.util.EncodingHelper;
import java.util.Arrays;
import java.util.NoSuchElementException;
import java.util.Objects;
import org.eclipse.digitaltwin.aas4j.v3.model.OperationVariable;
import org.eclipse.digitaltwin.aas4j.v3.model.Property;


/**
 * Inspection of operation results and the endpoints they return.
 */
public final class OperationResults {

    private OperationResults() {

    }


    /**
     * The output property with the given idShort the operation returned.
     *
     * @param operationResult the operation result to look in
     * @param idShort the idShort of the output property
     * @return the output property
     * @throws NoSuchElementException if no such output property is present
     */
    public static Property operationResultProperty(OperationVariable[] operationResult, String idShort) {
        return (Property) Arrays.stream(operationResult)
                .map(OperationVariable::getValue)
                .filter(x -> Objects.equals(x.getIdShort(), idShort))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException(String.format("no '%s' output variable present", idShort)));
    }


    /**
     * The identifier encoded in the last URL path segment of the given endpoint.
     *
     * @param endpoint the endpoint URL
     * @return the decoded identifier
     */
    public static String endpointIdentifier(String endpoint) {
        return EncodingHelper.base64UrlDecode(Arrays.stream(endpoint.split("/")).toList().getLast());
    }
}

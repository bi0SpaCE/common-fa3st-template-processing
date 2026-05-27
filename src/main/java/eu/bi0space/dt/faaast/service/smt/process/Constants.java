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
package eu.bi0space.dt.faaast.service.smt.process;

import de.fraunhofer.iosb.ilt.faaast.service.util.ReferenceBuilder;
import org.eclipse.digitaltwin.aas4j.v3.model.Reference;


/**
 * Constants for SMT Simulation Processor.
 */
public class Constants {
    private Constants() {}

    private static final String VERSION_SUFFIX = "";

    private static Reference build(String path) {
        return ReferenceBuilder.global(String.format("https://bi0space.com/aas%s%s", path, VERSION_SUFFIX));
    }


    private static Reference smtProcess(String path) {
        return build("/smt/Process" + path);
    }


    private static Reference smtBatch(String path) {
        return build("/smt/Batch" + path);
    }


    private static Reference qualifier(String path) {
        return build("/smt/qualifier" + path);
    }

    // SMT Process
    public static final Reference SMT_PROCESS_SEMANTIC_ID = smtProcess("");
    public static final Reference PROCESS_PROPERTY_SEMANTIC_ID = smtProcess("/Property");
    public static final Reference PROCESS_CREATE_BATCH_SEMANTIC_ID = smtProcess("/CreateBatch");
    public static final Reference PROCESS_CREATE_BATCH_BATCH_ID_SEMANTIC_ID = smtProcess("/CreateBatch/BatchID");
    public static final Reference PROCESS_CREATE_BATCH_START_SEMANTIC_ID = smtProcess("/CreateBatch/Start");
    public static final Reference PROCESS_CREATE_BATCH_END_SEMANTIC_ID = smtProcess("/CreateBatch/End");
    public static final Reference PROCESS_CREATE_BATCH_OUTPUT_AMOUNT_SEMANTIC_ID = smtProcess("/CreateBatch/OutputAmount");
    public static final Reference PROCESS_CREATE_BATCH_OUTPUT_UNIT_SEMANTIC_ID = smtProcess("/CreateBatch/OutputUnit");
    public static final Reference PROCESS_CREATE_BATCH_BATCH_ENDPOINT_SEMANTIC_ID = smtProcess("/CreateBatch/BatchEndpoint");
    public static final Reference PROCESS_SERVICES_SEMANTIC_ID = smtProcess("/Services");
    public static final Reference PROCESS_SERVICES_SERVICE_SEMANTIC_ID = smtProcess("/Services/Service");
    public static final Reference PROCESS_BATCH_TEMPLATE_SEMANTIC_ID = smtProcess("/BatchTemplate");
    public static final Reference PROCESS_DPP_TEMPLATE_SEMANTIC_ID = smtProcess("/DPPTemplate");

    public static final String PROCESS_CREATE_BATCH_ID_SHORT = "CreateBatch";
    public static final String PROCESS_CREATE_BATCH_BATCH_ID_ID_SHORT = "BatchID";
    public static final String PROCESS_CREATE_BATCH_START_ID_SHORT = "Start";
    public static final String PROCESS_CREATE_BATCH_END_ID_SHORT = "End";
    public static final String PROCESS_CREATE_BATCH_OUTPUT_AMOUNT_ID_SHORT = "OutputAmount";
    public static final String PROCESS_CREATE_BATCH_OUTPUT_UNIT_ID_SHORT = "OutputUnit";
    public static final String PROCESS_CREATE_BATCH_BATCH_ENDPOINT_ID_SHORT = "BatchEndpoint";
    public static final String PROCESS_SERVICES_ID_SHORT = "Services";
    public static final String PROCESS_BATCH_TEMPLATE_ID_SHORT = "BatchTemplate";
    public static final String PROCESS_DPP_TEMPLATE_ID_SHORT = "DPPTemplate";

    // SMT Batch
    public static final Reference SMT_BATCH_SEMANTIC_ID = smtBatch("");
    public static final Reference BATCH_PROPERTY_SEMANTIC_ID = smtBatch("/Property");
    public static final Reference BATCH_BATCH_NO_SEMANTIC_ID = smtBatch("/BatchNo");
    public static final Reference BATCH_START_SEMANTIC_ID = smtBatch("/Start");
    public static final Reference BATCH_END_SEMANTIC_ID = smtBatch("/End");
    public static final Reference BATCH_OUTPUT_UNIT_SEMANTIC_ID = smtBatch("/OutputUnit");
    public static final Reference BATCH_OUTPUT_AMOUNT_SEMANTIC_ID = smtBatch("/OutputAmount");
    public static final Reference BATCH_TAG_SEMANTIC_ID = smtBatch("/Tag");
    public static final Reference BATCH_DPP_SEMANTIC_ID = smtBatch("/DPP");
    public static final Reference BATCH_CREATE_DPP_SEMANTIC_ID = smtProcess("/CreateDPP");
    public static final Reference BATCH_CREATE_DPP_DPP_ENDPOINT_SEMANTIC_ID = smtProcess("/CreateDPP/DPPEndpoint");

    public static final String BATCH_BATCH_NO_ID_SHORT = "BatchNo";
    public static final String BATCH_START_ID_SHORT = "Start";
    public static final String BATCH_END_ID_SHORT = "End";
    public static final String BATCH_OUTPUT_UNIT_ID_SHORT = "OutputUnit";
    public static final String BATCH_OUTPUT_AMOUNT_ID_SHORT = "OutputAmount";
    public static final String BATCH_TAG_ID_SHORT = "Tag";
    public static final String BATCH_DPP_ID_SHORT = "DPP";
    public static final String BATCH_CREATE_DPP_ID_SHORT = "CreateDPP";
    public static final String BATCH_CREATE_DPP_DPP_ENDPOINT_ID_SHORT = "DPPEndpoint";

    // Qualifiers
    public static final Reference QUALIFIER_SMT_CARDINALITY_SEMANTIC_ID = ReferenceBuilder.global("https://admin-shell.io/SubmodelTemplates/Cardinality/1/0");
    public static final String QUALIFIER_SMT_CARDINALITY_TYPE = "SMT/Cardinality";

    public static final Reference QUALIFIER_PROPERTY_SOURCE_SEMANTIC_ID = qualifier("/PropertySource");
    public static final String QUALIFIER_PROPERTY_SOURCE_TYPE_SENSOR_ID = "SensorID";
    public static final String QUALIFIER_PROPERTY_SOURCE_TYPE_USER_PROVIDED = "UserProvided";
    public static final String QUALIFIER_PROPERTY_SOURCE_TYPE_COMPUTED = "Computed";

    public static final Reference QUALIFIER_SERVICE_EXECUTION_SEMANTIC_ID = qualifier("/ServiceExecution");
    public static final String QUALIFIER_SERVICE_EXECUTION_TYPE_BATCH_LEVEL = "BatchLevel";
    public static final String QUALIFIER_SERVICE_EXECUTION_TYPE_USER_TRIGGERED = "UserTriggered";
    public static final String QUALIFIER_SERVICE_EXECUTION_TYPE_USER_ASYNC = "Async";
    public static final String QUALIFIER_SERVICE_EXECUTION_TYPE_SINGLETON = "Singleton";

    // Placeholders
    public static final String ID_PLACEHOLER = "${id}";
}

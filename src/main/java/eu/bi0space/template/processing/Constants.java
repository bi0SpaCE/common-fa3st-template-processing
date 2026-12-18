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
package eu.bi0space.template.processing;

import de.fraunhofer.iosb.ilt.faaast.service.util.ReferenceBuilder;
import org.eclipse.digitaltwin.aas4j.v3.model.Reference;


/**
 * Constants for SMT Simulation Processor.
 */
public class Constants {

    protected Constants() {}

    private static final String VERSION_SUFFIX = "";

    public static Reference build(String path) {
        return ReferenceBuilder.global(String.format("https://bi0space.com/aas%s%s", path, VERSION_SUFFIX));
    }


    public static Reference qualifier(String path) {
        return build("/template/qualifier" + path);
    }

    // Arguments for user-provided properties as part of Create... operations
    public static final String CREATE_ARGUMENT_USER_PROVIDED_PROPERTIES_ID_SHORT = "UserProvidedProperties";
    public static final String CREATE_ARGUMENT_USER_PROVIDED_PROPERTIES_REFERENCE_ID_SHORT = "Reference";
    public static final String CREATE_ARGUMENT_USER_PROVIDED_PROPERTIES_NAME_ID_SHORT = "Name";
    public static final String CREATE_ARGUMENT_USER_PROVIDED_PROPERTIES_DESCRIPTION_ID_SHORT = "Description";
    public static final String CREATE_ARGUMENT_USER_PROVIDED_PROPERTIES_DATATYPE_ID_SHORT = "Datatype";
    public static final String CREATE_ARGUMENT_USER_PROVIDED_PROPERTIES_VALUE_ID_SHORT = "Value";

    // AAS Qualifiers
    public static final Reference QUALIFIER_SMT_CARDINALITY_SEMANTIC_ID = ReferenceBuilder.global("https://admin-shell.io/SubmodelTemplates/Cardinality/1/0");
    public static final String QUALIFIER_SMT_CARDINALITY_TYPE = "SMT/Cardinality";

    // bi0SpaCE Qualifiers
    public static final Reference QUALIFIER_TEMPLATE_EXPRESSION_SEMANTIC_ID = qualifier("/Expression");
    public static final Reference QUALIFIER_TEMPLATE_USER_PROVIDED_SEMANTIC_ID = qualifier("/UserProvided");
    public static final Reference QUALIFIER_TEMPLATE_SENSOR_PROVIDED_SEMANTIC_ID = qualifier("/SensorProvided");

    public static final Reference QUALIFIER_SERVICE_EXECUTION_SEMANTIC_ID = qualifier("/ServiceExecution");
    public static final String QUALIFIER_SERVICE_EXECUTION_TYPE_BATCH_LEVEL = "BatchLevel";
    public static final String QUALIFIER_SERVICE_EXECUTION_TYPE_USER_TRIGGERED = "UserTriggered";
    public static final String QUALIFIER_SERVICE_EXECUTION_TYPE_USER_ASYNC = "Async";
    public static final String QUALIFIER_SERVICE_EXECUTION_TYPE_SINGLETON = "Singleton";

    // Placeholders
    public static final String ID_PLACEHOLER = "${id}";

    // Fields
    public static final String FIELD_IDENTIFIABLE_ID = "id";

    // Other
    public static final String SENSOR_ID_PROPERTY_SEPARATOR = ":";
    public static final String THIS = "$this";

    // Service: Sensor
    public static final String SERVICE_SENSOR_ID_SHORT = "Sensor";

    // Service: QR
    public static final String SERVICE_QR_ID_SHORT = "QR";
    public static final String SERVICE_QR_BATCH_ID_ID_SHORT = "BatchID";
    public static final String SERVICE_QR_QR_CODE_ID_SHORT = "QRCode";

    // Service: SCES
    public static final String SERVICE_SCES_ID_SHORT = "SCES";

    // Service: MFT
    public static final String SERVICE_MFT_ID_SHORT = "MFT";
    public static final String SERVICE_MFT_BATCH_ID_ID_SHORT = "BatchID";
    public static final String SERVICE_MFT_MATERIALS_ID_SHORT = "Materials";

    private static Reference smtProcessDT(String path) {
        return build("/smt/Process" + path);
    }

    // SMT Process
    public static final Reference SMT_PROCESS_SEMANTIC_ID = smtProcessDT("");
    public static final Reference PROCESS_PROPERTY_SEMANTIC_ID = smtProcessDT("/Property");
    public static final Reference PROCESS_CREATE_BATCH_DT_SEMANTIC_ID = smtProcessDT("/CreateBatchDT");
    public static final Reference PROCESS_CREATE_BATCH_DT_BATCH_ID_SEMANTIC_ID = smtProcessDT("/CreateBatchDT/BatchID");
    public static final Reference PROCESS_CREATE_BATCH_DT_START_SEMANTIC_ID = smtProcessDT("/CreateBatchDT/Start");
    public static final Reference PROCESS_CREATE_BATCH_DT_END_SEMANTIC_ID = smtProcessDT("/CreateBatchDT/End");
    public static final Reference PROCESS_CREATE_BATCH_DT_OUTPUT_AMOUNT_SEMANTIC_ID = smtProcessDT("/CreateBatchDT/OutputAmount");
    public static final Reference PROCESS_CREATE_BATCH_DT_OUTPUT_UNIT_SEMANTIC_ID = smtProcessDT("/CreateBatchDT/OutputUnit");
    public static final Reference PROCESS_CREATE_BATCH_DT_BATCH_ENDPOINT_SEMANTIC_ID = smtProcessDT("/CreateBatchDT/BatchEndpoint");
    public static final Reference PROCESS_SERVICES_SEMANTIC_ID = smtProcessDT("/Services");
    public static final Reference PROCESS_SERVICES_SERVICE_SEMANTIC_ID = smtProcessDT("/Services/Service");
    public static final Reference PROCESS_BATCH_DT_TEMPLATE_SEMANTIC_ID = smtProcessDT("/BatchDTTemplate");
    public static final Reference PROCESS_BATCH_DPP_TEMPLATE_SEMANTIC_ID = smtProcessDT("/BatchDPPTemplate");
    public static final Reference PROCESS_PRODUCT_DPP_TEMPLATE_SEMANTIC_ID = smtProcessDT("/ProductDPPTemplate");

    public static final String PROCESS_SERVICES_ID_SHORT = "Services";
    public static final String PROCESS_CREATE_BATCH_DT_ID_SHORT = "CreateBatchDT";
    public static final String PROCESS_CREATE_BATCH_DT_BATCH_ID_ID_SHORT = "BatchID";
    public static final String PROCESS_CREATE_BATCH_DT_START_ID_SHORT = "Start";
    public static final String PROCESS_CREATE_BATCH_DT_END_ID_SHORT = "End";
    public static final String PROCESS_CREATE_BATCH_DT_OUTPUT_AMOUNT_ID_SHORT = "OutputAmount";
    public static final String PROCESS_CREATE_BATCH_DT_OUTPUT_UNIT_ID_SHORT = "OutputUnit";

    public static final String PROCESS_CREATE_BATCH_DT_BATCH_ENDPOINT_ID_SHORT = "BatchEndpoint";

    public static final String PROCESS_BATCH_DT_TEMPLATE_ID_SHORT = "BatchDTTemplate";
    public static final String PROCESS_BATCH_DPP_TEMPLATE_ID_SHORT = "BatchDPPTemplate";
    public static final String PROCESS_PRODUCT_DPP_TEMPLATE_ID_SHORT = "ProductDPPTemplate";

    // SMT Batch
    private static Reference smtBatchDT(String path) {
        return build("/smt/Batch" + path);
    }

    public static final Reference SMT_BATCH_SEMANTIC_ID = smtBatchDT("");
    public static final Reference BATCH_PROPERTY_SEMANTIC_ID = smtBatchDT("/Property");
    public static final Reference BATCH_BATCH_NO_SEMANTIC_ID = smtBatchDT("/BatchNo");
    public static final Reference BATCH_START_SEMANTIC_ID = smtBatchDT("/Start");
    public static final Reference BATCH_END_SEMANTIC_ID = smtBatchDT("/End");
    public static final Reference BATCH_OUTPUT_UNIT_SEMANTIC_ID = smtBatchDT("/OutputUnit");
    public static final Reference BATCH_OUTPUT_AMOUNT_SEMANTIC_ID = smtBatchDT("/OutputAmount");
    public static final Reference BATCH_TAG_SEMANTIC_ID = smtBatchDT("/Tag");
    public static final Reference BATCH_BATCH_DPP_SEMANTIC_ID = smtBatchDT("/BatchDPP");
    public static final Reference BATCH_PRODUCT_DPPS_SEMANTIC_ID = smtBatchDT("/ProductDPPs");
    public static final Reference BATCH_PRODUCT_DPPS_ENDPOINT_SEMANTIC_ID = smtBatchDT("/ProductDPPs/Endpoint");
    public static final Reference BATCH_PRODUCT_DPPS_AAS_ENDPOINT_SEMANTIC_ID = smtBatchDT("/ProductDPPs/AASEndpoint");
    public static final Reference BATCH_PRODUCT_DPPS_DPP_ENDPOINT_SEMANTIC_ID = smtBatchDT("/ProductDPPs/DPPEndpoint");
    public static final Reference BATCH_CREATE_BATCH_DPP_SEMANTIC_ID = smtBatchDT("/CreateBatchDPP");
    public static final Reference BATCH_CREATE_BATCH_DPP_AAS_ENDPOINT_SEMANTIC_ID = smtBatchDT("/CreateBatchDPP/AASEndpoint");
    public static final Reference BATCH_CREATE_BATCH_DPP_DPP_ENDPOINT_SEMANTIC_ID = smtBatchDT("/CreateBatchDPP/DPPEndpoint");
    public static final Reference BATCH_CREATE_PRODUCT_DPPS_SEMANTIC_ID = smtBatchDT("/CreateProductDPPs");
    public static final Reference BATCH_CREATE_PRODUCT_DPPS_ENDPOINTS_SEMANTIC_ID = smtBatchDT("/CreateProductDPPs/Endpoints");
    public static final Reference BATCH_CREATE_PRODUCT_DPPS_ENDPOINTS_ENDPOINT_SEMANTIC_ID = smtBatchDT("/CreateProductDPPs/Endpoints/Endpoint");
    public static final Reference BATCH_CREATE_PRODUCT_DPPS_ENDPOINTS_AAS_ENDPOINT_SEMANTIC_ID = smtBatchDT("/CreateProductDPPs/Endpoints/AASEndpoint");
    public static final Reference BATCH_CREATE_PRODUCT_DPPS_ENDPOINTS_DPP_ENDPOINT_SEMANTIC_ID = smtBatchDT("/CreateProductDPPs/Endpoints/DPPEndpoint");

    public static final String BATCH_BATCH_ID_ID_SHORT = "BatchID";
    public static final String BATCH_BATCH_NO_ID_SHORT = "BatchNo";
    public static final String BATCH_START_ID_SHORT = "Start";
    public static final String BATCH_END_ID_SHORT = "End";
    public static final String BATCH_OUTPUT_UNIT_ID_SHORT = "OutputUnit";
    public static final String BATCH_OUTPUT_AMOUNT_ID_SHORT = "OutputAmount";
    public static final String BATCH_USER_PROVIDED_PROPERTIES_ID_SHORT = "UserProvidedProperties";
    public static final String BATCH_TAG_ID_SHORT = "Tag";
    public static final String BATCH_BATCH_DPP_ID_SHORT = "BatchDPP";
    public static final String BATCH_BATCH_DPP_AAS_ENDPOINT_ID_SHORT = "AASEndpoint";
    public static final String BATCH_BATCH_DPP_DPP_ENDPOINT_ID_SHORT = "DPPEndpoint";
    public static final String BATCH_PRODUCT_DPPS_ID_SHORT = "ProductDPPs";
    public static final String BATCH_PRODUCT_DPPS_ENDPOINTS_ID_SHORT = "Endpoints";
    public static final String BATCH_PRODUCT_DPPS_ENDPOINTS_AAS_ENDPOINT_ID_SHORT = "AASEndpoints";
    public static final String BATCH_PRODUCT_DPPS_ENDPOINTS_DPP_ENDPOINT_ID_SHORT = "DPPEndpoints";

    public static final String BATCH_CREATE_BATCH_DPP_ID_SHORT = "CreateBatchDPP";
    public static final String BATCH_CREATE_BATCH_DPP_AAS_ENDPOINT_ID_SHORT = "AASEndpoint";
    public static final String BATCH_CREATE_BATCH_DPP_DPP_ENDPOINT_ID_SHORT = "DPPEndpoint";

    public static final String BATCH_CREATE_PRODUCT_DPPS_ID_SHORT = "CreateProductDPPs";
    public static final String BATCH_CREATE_PRODUCT_DPPS_ENDPOINTS_ID_SHORT = "Endpoints";
    public static final String BATCH_CREATE_PRODUCT_DPPS_ENDPOINTS_AAS_ENDPOINT_ID_SHORT = "AASEndpoint";
    public static final String BATCH_CREATE_PRODUCT_DPPS_ENDPOINTS_DPP_ENDPOINT_ID_SHORT = "DPPEndpoint";

    // SMT DPP Metadata
    public static final Reference DPP_METADATA_V1_SEMANTIC_ID = ReferenceBuilder.global("https://admin-shell.io/idta/cds/dppMetadata/1");
    public static final Reference DPP_METADATA_V2_SEMANTIC_ID = ReferenceBuilder.global("https://admin-shell.io/idta/cds/dppMetadata/2");
    public static final Reference DPP_METADATA_CONTENT_SPECIFICATION_ID_SEMANTIC_ID = ReferenceBuilder.global("https://admin-shell.io/idta/cds/contentSpecificationIds/1");

    public static final String DPP_METADATA_CONTENT_SPECIFICATION_ID_ID_SHORT = "contentSpecificationId";
}

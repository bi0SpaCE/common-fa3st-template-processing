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
package eu.bi0space.dt.faaast.service.smt.process.v01;

import de.fraunhofer.iosb.ilt.faaast.service.util.ReferenceBuilder;
import eu.bi0space.dt.faaast.service.smt.process.v02.*;
import org.eclipse.digitaltwin.aas4j.v3.model.Reference;


/**
 * Constants for SMT Simulation Processor.
 */
public class Constants {
    private Constants() {}

    public static final Reference SEMANTIC_ID_SMT_PROCESS = ReferenceBuilder.global("https://bi0space.com/aas/smt/process-dt/process-dt");
    public static final Reference SEMANTIC_ID_PRODUCT = ReferenceBuilder.global("https://bi0space.com/aas/smt/product");
    public static final Reference SEMANTIC_ID_PRODUCT_DOCUMENTS = ReferenceBuilder.global("https://bi0space.com/aas/smt/product/documents");
    public static final Reference SEMANTIC_ID_PRODUCT_DOCUMENT = ReferenceBuilder.global("https://bi0space.com/aas/smt/product/document");
    public static final Reference SEMANTIC_ID_COMPANY = ReferenceBuilder.global("https://bi0space.com/aas/smt/company");
    public static final Reference SEMANTIC_ID_COMPANY_COUNTRY_CODE = ReferenceBuilder.global("https://bi0space.com/aas/smt/company/country-code");
    public static final Reference SEMANTIC_ID_COMPANY_CITY = ReferenceBuilder.global("https://bi0space.com/aas/smt/company/city");
    public static final Reference SEMANTIC_ID_COMPANY_ZIP_CODE = ReferenceBuilder.global("https://bi0space.com/aas/smt/company/zip-code");
    public static final Reference SEMANTIC_ID_COMPANY_LOGO = ReferenceBuilder.global("https://bi0space.com/aas/smt/company/logo");
    public static final Reference SEMANTIC_ID_PROCESS_PROPERTIES = ReferenceBuilder.global("https://bi0space.com/aas/smt/process/properties");
    public static final Reference SEMANTIC_ID_SENSOR_PROPERTY = ReferenceBuilder.global("https://bi0space.com/aas/smt/sensor-property");
    public static final Reference SEMANTIC_ID_PROPERTY = ReferenceBuilder.global("https://bi0space.com/aas/smt/property");
    public static final Reference SEMANTIC_ID_SENSOR = ReferenceBuilder.global("https://bi0space.com/aas/smt/sensor");
    public static final Reference SEMANTIC_ID_BATCH_TEMPLATE = ReferenceBuilder.global("https://bi0space.com/aas/smt/batch-template");
    public static final Reference SEMANTIC_ID_DPP_TEMPLATES = ReferenceBuilder.global("https://bi0space.com/aas/smt/dpp-templates");
    public static final Reference SEMANTIC_ID_DPP_TEMPLATE = ReferenceBuilder.global("https://bi0space.com/aas/smt/dpp-template");
    public static final Reference SEMANTIC_ID_SERVICES = ReferenceBuilder.global("https://bi0space.com/aas/smt/services");
    public static final Reference SEMANTIC_ID_SERVICE = ReferenceBuilder.global("https://bi0space.com/aas/smt/service");
    public static final Reference SEMANTIC_ID_BATCHES = ReferenceBuilder.global("https://bi0space.com/aas/smt/batches");
    public static final Reference SEMANTIC_ID_BATCH = ReferenceBuilder.global("https://bi0space.com/aas/smt/batch");
    public static final Reference SEMANTIC_ID_BATCH_BATCH_NO = ReferenceBuilder.global("https://bi0space.com/aas/smt/batch/batch-no");
    public static final Reference SEMANTIC_ID_BATCH_START = ReferenceBuilder.global("https://bi0space.com/aas/smt/batch/start");
    public static final Reference SEMANTIC_ID_BATCH_END = ReferenceBuilder.global("https://bi0space.com/aas/smt/batch/end");
    public static final Reference SEMANTIC_ID_BATCH_OUTPUT_UNIT = ReferenceBuilder.global("https://bi0space.com/aas/smt/batch/output-unit");
    public static final Reference SEMANTIC_ID_BATCH_OUTPUT_AMOUNT = ReferenceBuilder.global("https://bi0space.com/aas/smt/batch/output-amount");
    public static final Reference SEMANTIC_ID_BATCH_TAG = ReferenceBuilder.global("https://bi0space.com/aas/smt/batch/tag");
    public static final Reference SEMANTIC_ID_BATCH_DOCUMENTS = ReferenceBuilder.global("https://bi0space.com/aas/smt/batch/documents");
    public static final Reference SEMANTIC_ID_BATCH_DOCUMENT = ReferenceBuilder.global("https://bi0space.com/aas/smt/batch/document");
    public static final Reference SEMANTIC_ID_OP_CREATE_BATCH_DT = ReferenceBuilder.global("https://bi0space.com/aas/smt/process/create-batch-dt");
    public static final Reference SEMANTIC_ID_ARG_CREATE_BATCH_DT_IN_BATCH_ID = ReferenceBuilder.global("https://bi0space.com/aas/smt/process/create-batch-dt/input/batch-id");
    public static final Reference SEMANTIC_ID_ARG_CREATE_BATCH_DT_IN_START = ReferenceBuilder.global("https://bi0space.com/aas/smt/process/create-batch-dt/input/start");
    public static final Reference SEMANTIC_ID_ARG_CREATE_BATCH_DT_IN_END = ReferenceBuilder.global("https://bi0space.com/aas/smt/process/create-batch-dt/input/end");
    public static final Reference SEMANTIC_ID_ARG_CREATE_BATCH_DT_OUT_BATCH_ID = ReferenceBuilder.global("https://bi0space.com/aas/smt/process/create-batch-dt/output/batch-id");

    public static final String ID_SHORT_PRODUCT = "Product";
    public static final String ID_SHORT_PRODUCT_EAN = "EAN";
    public static final String ID_SHORT_PRODUCT_DOCUMENTS = "Documents";
    public static final String ID_SHORT_COMPANY = "Company";
    public static final String ID_SHORT_COMPANY_COUNTRY_CODE = "CountryCode";
    public static final String ID_SHORT_COMPANY_CITY = "City";
    public static final String ID_SHORT_COMPANY_STREET = "Street";
    public static final String ID_SHORT_COMPANY_ZIP_CODE = "ZipCode";
    public static final String ID_SHORT_COMPANY_LOGO = "Logo";
    public static final String ID_SHORT_PROPERTIES = "Properties";
    public static final String ID_SHORT_PROPERTY = "Property";
    public static final String ID_SHORT_SENSOR = "Sensor";
    public static final String ID_SHORT_DPP_TEMPLATES = "DPPTemplates";
    public static final String ID_SHORT_SERVICES = "Services";
    public static final String ID_SHORT_BATCHES = "Batches";
    public static final String ID_SHORT_BATCH_BATCH_NO = "BatchNo";
    public static final String ID_SHORT_BATCH_START = "Start";
    public static final String ID_SHORT_BATCH_END = "END";
    public static final String ID_SHORT_BATCH_OUTPUT_UNIT = "OutputUnit";
    public static final String ID_SHORT_BATCH_OUTPUT_AMOUNT = "OutputAmount";
    public static final String ID_SHORT_BATCH_TAG = "Tag";
    public static final String ID_SHORT_BATCH_DOCUMENTS = "Documents";
    public static final String ID_SHORT_OP_CREATE_BATCH_DT = "CreateBatchDT";
    public static final String ID_SHORT_ARG_CREATE_BATCH_DT_IN_BATCH_ID = "BatchID";
    public static final String ID_SHORT_ARG_CREATE_BATCH_DT_IN_START = "Start";
    public static final String ID_SHORT_ARG_CREATE_BATCH_DT_IN_END = "End";
    public static final String ID_SHORT_ARG_CREATE_BATCH_DT_OUT_BATCH_ID = "BatchID";
}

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

import static java.util.Optional.ofNullable;

import de.fraunhofer.iosb.ilt.faaast.service.ServiceContext;
import de.fraunhofer.iosb.ilt.faaast.service.assetconnection.AssetConnectionConfig;
import de.fraunhofer.iosb.ilt.faaast.service.assetconnection.mqtt.MqttAssetConnectionConfig;
import de.fraunhofer.iosb.ilt.faaast.service.assetconnection.mqtt.provider.config.MqttSubscriptionProviderConfig;
import de.fraunhofer.iosb.ilt.faaast.service.model.IdShortPath;
import de.fraunhofer.iosb.ilt.faaast.service.model.SubmodelElementIdentifier;
import de.fraunhofer.iosb.ilt.faaast.service.model.exception.ResourceNotFoundException;
import de.fraunhofer.iosb.ilt.faaast.service.util.EnvironmentHelper;
import de.fraunhofer.iosb.ilt.faaast.service.util.ReferenceBuilder;
import de.fraunhofer.iosb.ilt.faaast.service.util.ReferenceHelper;
import eu.bi0space.template.processing.config.DCOFConfig;
import eu.bi0space.template.processing.exception.TemplateException;
import eu.bi0space.template.processing.model.OperationInfo;
import eu.bi0space.template.processing.model.SensorLink;
import eu.bi0space.template.processing.util.TemplateHelper;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.eclipse.digitaltwin.aas4j.v3.model.KeyTypes;
import org.eclipse.digitaltwin.aas4j.v3.model.Operation;
import org.eclipse.digitaltwin.aas4j.v3.model.Reference;
import org.eclipse.digitaltwin.aas4j.v3.model.Submodel;


/**
 * Manages connections for property synchronization and operation invocation.
 */
public class ConnectionManager {

    private final ServiceContext serviceContext;
    private final DCOFConfig config;
    private final Map<IdShortPath, OperationInfo> mandatoryOperations;
    private final Map<IdShortPath, OperationInfo> optionalOperations;
    private final Map<Reference, AssetConnectionConfig> propertyMappings = new HashMap<>();
    private final Map<Reference, OperationInfo> operationMappings = new HashMap<>();

    public ConnectionManager(
            ServiceContext serviceContext,
            DCOFConfig config,
            Map<IdShortPath, OperationInfo> mandatoryOperations,
            Map<IdShortPath, OperationInfo> optionalOperations) {
        this.serviceContext = serviceContext;
        this.config = config;
        this.mandatoryOperations = mandatoryOperations;
        this.optionalOperations = optionalOperations;
    }


    /**
     * Makes sure property connections are synchronized.
     *
     * @param submodel the submodel to sync the properties for
     */
    public void syncPropertySubscriptions(Submodel submodel) {
        Map<Reference, List<SensorLink>> sensorProvidedProperties = TemplateHelper.findSensorProvidedProperties(submodel);
        sensorProvidedProperties.entrySet().stream()
                .forEach(x -> {
                    AssetConnectionConfig newAssetConnection = toAssetConnectionConfig(x.getKey(), x.getValue().getFirst());
                    if (ReferenceHelper.containsSameReference(propertyMappings, x.getKey())) {
                        AssetConnectionConfig oldAssetConnection = ReferenceHelper.getEntryBySameReference(propertyMappings, x.getKey()).getValue();
                        if (x.getValue().isEmpty()) {
                            deletePropertySubscription(x.getKey());
                        }
                        else {
                            if (!Objects.equals(oldAssetConnection, newAssetConnection)) {
                                updatePropertySubscription(x.getKey(), newAssetConnection);
                            }
                        }
                    }
                    else {
                        createPropertySubscription(x.getKey(), newAssetConnection);
                    }
                });
        propertyMappings.keySet().stream()
                .filter(x -> ReferenceHelper.startsWith(x, ReferenceBuilder.forSubmodel(submodel)))
                .filter(x -> !ReferenceHelper.containsSameReference(sensorProvidedProperties, x))
                .forEach(this::deletePropertySubscription);
    }


    /**
     * Makes sure operation handlers are synchronized.
     *
     * @param submodel the submodel
     */
    public void syncOperations(Submodel submodel) {
        mandatoryOperations.entrySet().stream().forEach(x -> {
            Reference reference = SubmodelElementIdentifier.builder()
                    .submodelId(submodel.getId())
                    .idShortPath(x.getKey())
                    .build()
                    .toReference();
            try {
                EnvironmentHelper.resolve(reference, submodel, Operation.class);
            }
            catch (ResourceNotFoundException e) {
                throw new TemplateException(String.format(
                        "missing mandatory operations (reference: %s)", ReferenceHelper.asString(reference)),
                        e);
            }
            if (!hasOperationProvider(reference)) {
                createOperationProvider(reference, x.getValue());
            }
        });
        List<Reference> currentOperations = optionalOperations.entrySet().stream()
                .map(x -> {
                    Reference reference = SubmodelElementIdentifier.builder()
                            .submodelId(submodel.getId())
                            .idShortPath(x.getKey())
                            .build()
                            .toReference();
                    try {
                        EnvironmentHelper.resolve(reference, submodel, Operation.class);
                        if (!hasOperationProvider(reference)) {
                            createOperationProvider(reference, x.getValue());
                        }
                        return reference;
                    }
                    catch (ResourceNotFoundException e) {
                        // ignore
                        return null;
                    }
                })
                .filter(Objects::nonNull)
                .toList();
        getOperationProviders(submodel.getId()).stream()
                .filter(x -> !currentOperations.contains(x))
                .forEach(this::deleteOperationProvider);
    }


    /**
     * Removed all property and operations synchronization for when a submodel is deleted.
     *
     * @param submodelId the ID of the submodel
     */
    public void delete(String submodelId) {
        propertyMappings.keySet().stream()
                .filter(x -> Objects.equals(submodelId, ReferenceHelper.findFirstKeyType(x, KeyTypes.SUBMODEL)))
                .forEach(this::deletePropertySubscription);
        propertyMappings.keySet().stream()
                .filter(x -> Objects.equals(submodelId, ReferenceHelper.findFirstKeyType(x, KeyTypes.SUBMODEL)))
                .forEach(this::deleteOperationProvider);
    }


    private AssetConnectionConfig toAssetConnectionConfig(Reference reference, SensorLink sensorLink) {
        return switch (sensorLink.getType()) {
            case MQTT -> toAssetConnectionConfigMqtt(reference, sensorLink);
            default -> throw new IllegalArgumentException(String.format("unsupported sensor link type: %s", sensorLink.getType().getName()));
        };
    }


    private AssetConnectionConfig toAssetConnectionConfigMqtt(Reference reference, SensorLink sensorLink) {
        return MqttAssetConnectionConfig.builder()
                .serverUri(config.mqttEndpoint())
                .username(config.mqttUsername())
                .password(config.mqttPassword())
                .subscriptionProvider(reference, MqttSubscriptionProviderConfig.builder()
                        .format("JSON")
                        .topic(String.format("sensors/%s/%s/%s",
                                config.company(),
                                sensorLink.getSensorId(),
                                sensorLink.getProperty()))
                        .build())
                .build();
    }


    private void createPropertySubscription(Reference reference, AssetConnectionConfig config) {
        serviceContext.getAssetConnectionManager().updateConnections(List.of(), List.of(config));
        propertyMappings.put(reference, config);
    }


    private void updatePropertySubscription(Reference reference, AssetConnectionConfig config) {
        Map.Entry<Reference, AssetConnectionConfig> oldEntry = ReferenceHelper.getEntryBySameReference(propertyMappings, reference);
        serviceContext.getAssetConnectionManager().updateConnections(List.of(oldEntry.getValue()), List.of(config));
        propertyMappings.remove(oldEntry.getKey());
        propertyMappings.put(reference, config);
    }


    private void deletePropertySubscription(Reference reference) {
        Map.Entry<Reference, AssetConnectionConfig> oldEntry = ReferenceHelper.getEntryBySameReference(propertyMappings, reference);
        serviceContext.getAssetConnectionManager().updateConnections(List.of(oldEntry.getValue()), List.of());
        propertyMappings.remove(oldEntry.getKey());
    }


    private boolean hasOperationProvider(Reference reference) {
        return ofNullable(ReferenceHelper.getEntryBySameReference(operationMappings, reference)).map(Map.Entry::getValue).isPresent();
    }


    private List<Reference> getOperationProviders(String submodelId) {
        return operationMappings.keySet().stream()
                .filter(x -> ReferenceHelper.getEffectiveKeyType(x) == KeyTypes.OPERATION)
                .filter(x -> Objects.equals(ReferenceHelper.findFirstKeyType(x, KeyTypes.SUBMODEL), submodelId))
                .toList();
    }


    private void createOperationProvider(Reference reference, OperationInfo info) {
        info.create(reference, serviceContext);
        operationMappings.put(reference, info);
    }


    private void deleteOperationProvider(Reference reference) {
        if (!hasOperationProvider(reference)) {
            return;
        }
        Map.Entry<Reference, OperationInfo> entry = ReferenceHelper.getEntryBySameReference(operationMappings, reference);
        entry.getValue().delete(reference, serviceContext);
        operationMappings.remove(entry.getKey());
    }
}

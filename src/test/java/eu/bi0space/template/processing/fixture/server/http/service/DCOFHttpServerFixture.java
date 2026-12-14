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
package eu.bi0space.template.processing.fixture.server.http.service;

import eu.bi0space.template.processing.fixture.server.http.HttpServerFixture;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import tools.jackson.databind.ObjectMapper;


/**
 * Data Collection and Observation Framework HTTP endpoint stub
 */
public class DCOFHttpServerFixture extends HttpServerFixture {
    @Override
    protected void configureEndpoints() {
        super.configureEndpoints();

        stub(
                "GET",
                "/health",
                200,
                "application/json",
                "{\"status\":\"ok\"}");
    }


    public void doReturnSensorData(String sensorId, String propertyName, String start, String end, List<TimeSeriesElement> data) {
        Map<String, String> queryParams = new HashMap<>(Map.of("start", start, "end", end));
        if (propertyName != null) {
            queryParams.put("property", propertyName);
        }

        stub(
                "GET",
                String.format("/%s/measurements", sensorId),
                queryParams,
                200,
                "application/json",
                new ObjectMapper().writeValueAsString(new Measurements(data)));
    }


    private record Measurements(List<TimeSeriesElement> measurements) {

    }

}

package eu.bi0space.dt.faaast.service.smt.process.fixture.server.http.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import eu.bi0space.dt.faaast.service.smt.process.ProcessSubmodelTemplateProcessorTest;
import eu.bi0space.dt.faaast.service.smt.process.fixture.server.http.HttpServerFixture;

import java.time.Instant;
import java.util.List;
import java.util.Map;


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

    public void doReturnSensorData(String sensorId, String start, String end, List<ProcessSubmodelTemplateProcessorTest.TimeSeriesElement> data) throws JsonProcessingException {
        stub(
                "GET",
                "/measurements",
                Map.of("sensor", sensorId, "start", start, "end", end),
                200,
                "application/json",
                new ObjectMapper().writeValueAsString(data));
    }
}

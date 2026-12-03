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
package eu.bi0space.template.processing.server.http;

import eu.bi0space.template.processing.fixture.server.http.HttpServerFixture;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;


public class HttpServerFixtureTest {

    @Rule
    public final HttpServerFixture server = new HttpServerFixture();

    private final HttpClient client = HttpClient.newHttpClient();

    @Test
    public void testAssertCalledWithBodyPasses() throws Exception {
        server.stub("POST", "/measurements", 201, "application/json", "{\"ok\":true}");

        client.send(
                HttpRequest.newBuilder(server.uri("/measurements"))
                        .POST(HttpRequest.BodyPublishers.ofString("{\"value\":42}"))
                        .build(),
                HttpResponse.BodyHandlers.ofString());

        server.assertCalled("POST", "/measurements", "{\"value\":42}");
    }


    @Test
    public void testAssertCalledIgnoresMethodCaseAndQuery() throws Exception {
        server.stub(
                "GET",
                "/measurements",
                java.util.Map.of("sensor", "abc"),
                200,
                "application/json",
                "[]");

        client.send(
                HttpRequest.newBuilder(server.uri("/measurements?sensor=abc&limit=10"))
                        .GET()
                        .build(),
                HttpResponse.BodyHandlers.ofString());

        server.assertCalled("get", "/measurements");
        Assert.assertEquals(
                "abc",
                server.requests().getFirst().query().get("sensor"));
    }


    @Test
    public void testRecordsUnstubbedRequests() throws Exception {
        HttpResponse<String> response = client.send(
                HttpRequest.newBuilder(server.uri("/unknown")).GET().build(),
                HttpResponse.BodyHandlers.ofString());

        Assert.assertEquals(404, response.statusCode());
        server.assertCalled("GET", "/unknown", "");
    }


    @Test
    public void testAssertCalledWithWrongBodyFails() throws Exception {
        client.send(
                HttpRequest.newBuilder(server.uri("/measurements"))
                        .POST(HttpRequest.BodyPublishers.ofString("{\"value\":42}"))
                        .build(),
                HttpResponse.BodyHandlers.ofString());

        try {
            server.assertCalled("POST", "/measurements", "{\"value\":1}");
            Assert.fail("expected AssertionError because the body does not match");
        }
        catch (AssertionError expected) {
            // expected behavior
        }
    }


    @Test
    public void testAssertCalledWithoutRequestsFails() {
        try {
            server.assertCalled("POST", "/measurements");
            Assert.fail("expected AssertionError because no request was received");
        }
        catch (AssertionError expected) {
            // expected behavior
        }
    }
}

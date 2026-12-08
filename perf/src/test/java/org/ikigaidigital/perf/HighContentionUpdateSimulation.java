package org.ikigaidigital.perf;

import io.gatling.javaapi.core.ScenarioBuilder;
import io.gatling.javaapi.core.Simulation;
import io.gatling.javaapi.http.HttpProtocolBuilder;

import static io.gatling.javaapi.core.CoreDsl.atOnceUsers;
import static io.gatling.javaapi.core.CoreDsl.global;
import static io.gatling.javaapi.core.CoreDsl.rampUsers;
import static io.gatling.javaapi.core.CoreDsl.scenario;
import static io.gatling.javaapi.http.HttpDsl.http;
import static io.gatling.javaapi.http.HttpDsl.status;

public class HighContentionUpdateSimulation extends Simulation {

    private final HttpProtocolBuilder httpProtocol = http
            .baseUrl(PerfConfig.BASE_URL)
            .acceptHeader("application/json")
            .contentTypeHeader("application/json");

    private final ScenarioBuilder concurrentUpdates = scenario("Concurrent balance updates")
            .exec(http("Update balances")
                    .post("/api/time-deposits/update-balances")
                    .basicAuth(PerfConfig.OPERATOR_USER, PerfConfig.OPERATOR_PASSWORD)
                    .check(status().is(200)));

    {
        setUp(concurrentUpdates.injectOpen(atOnceUsers(20), rampUsers(20).during(5)))
                .protocols(httpProtocol)
                .assertions(
                        global().responseTime().max().lt(5000),
                        global().successfulRequests().percent().gt(99.0));
    }
}

package org.ikigaidigital.perf;

import io.gatling.javaapi.core.ScenarioBuilder;
import io.gatling.javaapi.core.Simulation;
import io.gatling.javaapi.http.HttpProtocolBuilder;

import static io.gatling.javaapi.core.CoreDsl.global;
import static io.gatling.javaapi.core.CoreDsl.pause;
import static io.gatling.javaapi.core.CoreDsl.rampUsers;
import static io.gatling.javaapi.core.CoreDsl.scenario;
import static io.gatling.javaapi.http.HttpDsl.http;
import static io.gatling.javaapi.http.HttpDsl.status;

public class MixedTrafficSimulation extends Simulation {

    private final HttpProtocolBuilder httpProtocol = http
            .baseUrl(PerfConfig.BASE_URL)
            .acceptHeader("application/json")
            .contentTypeHeader("application/json");

    private final ScenarioBuilder mixedTraffic = scenario("Mixed read and update traffic")
            .exec(http("Get time deposits")
                    .get("/api/time-deposits")
                    .basicAuth(PerfConfig.VIEWER_USER, PerfConfig.VIEWER_PASSWORD)
                    .check(status().is(200)))
            .pause(1)
            .exec(http("Update balances")
                    .post("/api/time-deposits/update-balances")
                    .basicAuth(PerfConfig.OPERATOR_USER, PerfConfig.OPERATOR_PASSWORD)
                    .check(status().is(200)));

    {
        setUp(mixedTraffic.injectOpen(rampUsers(5).during(10), rampUsers(10).during(30)))
                .protocols(httpProtocol)
                .assertions(
                        global().responseTime().max().lt(3000),
                        global().successfulRequests().percent().gt(95.0));
    }
}

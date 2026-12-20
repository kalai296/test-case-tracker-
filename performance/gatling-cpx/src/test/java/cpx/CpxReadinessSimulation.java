package cpx;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.ChainBuilder;
import io.gatling.javaapi.core.ScenarioBuilder;
import io.gatling.javaapi.core.Simulation;
import io.gatling.javaapi.http.HttpProtocolBuilder;
import java.time.Duration;

/** Gatling mirror of {@code playwright/perf/k6/cpx-readiness.js} — NFR-01 readiness p95. */
public class CpxReadinessSimulation extends Simulation {

    private static final String BASE =
            System.getProperty("cpxBaseUrl", System.getenv().getOrDefault("CPX_API_BASE_URL", "http://localhost:8082"));

    private static final String API = "/clinical-patient-experience/v1";

    HttpProtocolBuilder httpProtocol =
            http.baseUrl(BASE).acceptHeader("application/json").contentTypeHeader("application/json");

    ChainBuilder seed =
            exec(
                            http("create_appointment")
                                    .post(API + "/test/appointments")
                                    .body(StringBody(
                                            "{\"patientId\":\"P-GAT\",\"patientDob\":\"1990-01-15\",\"visitType\":\"OFFICE_FOLLOW_UP\"}"))
                                    .check(status().is(200), jsonPath("$.appointmentId").saveAs("appointmentId")))
                    .exec(
                            http("create_session")
                                    .post(API + "/appointments/#{appointmentId}/check-in-sessions")
                                    .check(status().is(200)));

    ScenarioBuilder readiness =
            scenario("CPX_readiness_NFR01")
                    .exec(seed)
                    .repeat(8)
                    .on(
                            exec(
                                    http("get_readiness")
                                            .get(API + "/appointments/#{appointmentId}/readiness")
                                            .check(status().is(200), jsonPath("$.readinessStatus").exists())));

    {
        setUp(readiness.injectOpen(rampUsers(15).during(Duration.ofSeconds(15))))
                .protocols(httpProtocol)
                .assertions(
                        global().responseTime().percentile3().lt(500),
                        global().successfulRequests().percent().gt(99.0));
    }
}
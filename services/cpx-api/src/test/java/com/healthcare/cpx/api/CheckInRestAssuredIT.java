package com.healthcare.cpx.api;

import com.healthcare.cpx.CpxApiApplication;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import static com.healthcare.cpx.api.CpxRestAssuredSupport.DEMO_DOB;
import static com.healthcare.cpx.api.CpxRestAssuredSupport.DEMO_OTP;
import static com.healthcare.cpx.api.CpxRestAssuredSupport.PREFIX;
import static com.healthcare.cpx.api.CpxRestAssuredSupport.cpx;
import static com.healthcare.cpx.api.CpxRestAssuredSupport.createSession;
import static com.healthcare.cpx.api.CpxRestAssuredSupport.createTestAppointment;
import static com.healthcare.cpx.api.CpxRestAssuredSupport.verifySession;
import static io.restassured.RestAssured.baseURI;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;

/**
 * Rest Assured mirror of {@code playwright/tests/api/cpx/check-in.spec.ts} — spec CPX-2026-001.
 */
@SpringBootTest(classes = CpxApiApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Tag("CPX")
@Tag("P0")
class CheckInRestAssuredIT {

    @LocalServerPort
    int port;

    @BeforeEach
    void bindRestAssured() {
        baseURI = "http://localhost";
        io.restassured.RestAssured.port = port;
    }

    @Test
    @DisplayName("US-01: eligible appointment creates invited session")
    void us01_eligibleAppointmentCreatesSession() {
        String appointmentId = createTestAppointment();
        cpx()
                .when()
                .post(PREFIX + "/appointments/" + appointmentId + "/check-in-sessions")
                .then()
                .statusCode(200)
                .body("status", equalTo("INVITED"))
                .body("tasks", hasSize(4));
    }

    @Test
    @DisplayName("US-01: ineligible visit type returns 400")
    void us01_ineligibleVisitTypeRejected() {
        cpx()
                .when()
                .post(PREFIX + "/appointments/apt-ineligible-1/check-in-sessions")
                .then()
                .statusCode(400);
    }

    @Test
    @DisplayName("US-02: successful verification moves session forward")
    void us02_verifySuccess() {
        String appointmentId = createTestAppointment();
        String sessionId = createSession(appointmentId);
        cpx()
                .body(
                        """
                        {"dateOfBirth":"%s","otp":"%s"}
                        """
                                .formatted(DEMO_DOB, DEMO_OTP))
                .when()
                .post(PREFIX + "/check-in-sessions/" + sessionId + "/verify")
                .then()
                .statusCode(200)
                .body("status", equalTo("INCOMPLETE"));
    }

    @Test
    @DisplayName("US-02: lockout after 3 failed OTP attempts")
    void us02_lockoutAfterFailedOtp() {
        String appointmentId = createTestAppointment();
        String sessionId = createSession(appointmentId);
        for (int i = 0; i < 3; i++) {
            cpx()
                    .body(
                            """
                            {"dateOfBirth":"%s","otp":"000000"}
                            """
                                    .formatted(DEMO_DOB))
                    .when()
                    .post(PREFIX + "/check-in-sessions/" + sessionId + "/verify")
                    .then()
                    .statusCode(400);
        }
        cpx()
                .when()
                .get(PREFIX + "/appointments/" + appointmentId + "/readiness")
                .then()
                .statusCode(200)
                .body("readinessStatus", equalTo("LOCKED"))
                .body("exceptions", hasItem("IDENTITY_LOCKOUT"));
    }

    @Test
    @DisplayName("US-03: medication task tags patient-reported source")
    void us03_medicationPatientReported() {
        String appointmentId = createTestAppointment();
        String sessionId = createSession(appointmentId);
        verifySession(sessionId);
        String medTaskId =
                cpx()
                        .when()
                        .get(PREFIX + "/check-in-sessions/" + sessionId)
                        .then()
                        .statusCode(200)
                        .extract()
                        .path("tasks.find { it.taskType == 'MEDICATIONS' }.taskId");

        cpx()
                .body(Map.of("payload", "{\"entry\":\"Metformin 500mg daily\"}"))
                .when()
                .patch(PREFIX + "/check-in-sessions/" + sessionId + "/tasks/" + medTaskId)
                .then()
                .statusCode(200)
                .body("tasks.find { it.taskType == 'MEDICATIONS' }.payload", containsString("PATIENT_REPORTED"));
    }

    @Test
    @DisplayName("readiness becomes READY when all tasks complete")
    void readinessReadyWhenComplete() {
        String appointmentId = createTestAppointment();
        String sessionId = createSession(appointmentId);
        verifySession(sessionId);

        String sessionJson =
                cpx()
                        .when()
                        .get(PREFIX + "/check-in-sessions/" + sessionId)
                        .then()
                        .statusCode(200)
                        .extract()
                        .asString();

        for (String taskId :
                io.restassured.path.json.JsonPath.from(sessionJson).getList("tasks.taskId", String.class)) {
            cpx()
                    .body("{\"payload\":\"{\\\"demo\\\":true}\"}")
                    .when()
                    .patch(PREFIX + "/check-in-sessions/" + sessionId + "/tasks/" + taskId)
                    .then()
                    .statusCode(200);
        }

        cpx()
                .when()
                .post(PREFIX + "/check-in-sessions/" + sessionId + "/complete")
                .then()
                .statusCode(200);

        cpx()
                .when()
                .get(PREFIX + "/appointments/" + appointmentId + "/readiness")
                .then()
                .statusCode(200)
                .body("readinessStatus", equalTo("READY"))
                .body("pendingTasks", hasSize(0));
    }
}
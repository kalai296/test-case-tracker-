package com.healthcare.cpx.api;

import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;

import static io.restassured.RestAssured.given;

/** Shared CPX API paths and demo patient credentials for Rest Assured ITs. */
public final class CpxRestAssuredSupport {

    public static final String PREFIX = "/clinical-patient-experience/v1";
    public static final String DEMO_DOB = "1990-01-15";
    public static final String DEMO_OTP = "123456";

    private CpxRestAssuredSupport() {}

    public static RequestSpecification cpx() {
        return given().contentType(ContentType.JSON).accept(ContentType.JSON);
    }

    public static String createTestAppointment() {
        return cpx()
                .body(
                        """
                        {"patientId":"P-RA","patientDob":"%s","visitType":"OFFICE_FOLLOW_UP"}
                        """
                                .formatted(DEMO_DOB))
                .when()
                .post(PREFIX + "/test/appointments")
                .then()
                .statusCode(200)
                .extract()
                .path("appointmentId");
    }

    public static String createSession(String appointmentId) {
        return cpx()
                .when()
                .post(PREFIX + "/appointments/" + appointmentId + "/check-in-sessions")
                .then()
                .statusCode(200)
                .extract()
                .path("sessionId");
    }

    public static void verifySession(String sessionId) {
        cpx()
                .body(
                        """
                        {"dateOfBirth":"%s","otp":"%s"}
                        """
                                .formatted(DEMO_DOB, DEMO_OTP))
                .when()
                .post(PREFIX + "/check-in-sessions/" + sessionId + "/verify")
                .then()
                .statusCode(200);
    }
}
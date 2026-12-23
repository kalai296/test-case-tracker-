package com.healthcare.cpx.api;

import com.healthcare.cpx.CpxApiApplication;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import static com.healthcare.cpx.api.CpxRestAssuredSupport.PREFIX;
import static com.healthcare.cpx.api.CpxRestAssuredSupport.cpx;
import static io.restassured.RestAssured.baseURI;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;

@SpringBootTest(classes = CpxApiApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Tag("CPX")
class CpxHealthRestAssuredIT {

    @LocalServerPort
    int port;

    @BeforeEach
    void bindRestAssured() {
        baseURI = "http://localhost";
        io.restassured.RestAssured.port = port;
    }

    @Test
    void health_returnsSpecMetadata() {
        cpx()
                .when()
                .get(PREFIX + "/health")
                .then()
                .statusCode(200)
                .body("ok", is(true))
                .body("product", equalTo("clinical-patient-experience"))
                .body("specId", equalTo("CPX-TEST"));
    }
}
package api.tests.reservations;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.anEmptyMap;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import api.models.ReservationRequest;
import api.utils.ReservationSteps;
import api.base.BaseTest;
import api.specs.Endpoints;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;

import io.restassured.http.ContentType;
import io.restassured.response.Response;
import java.util.Map;

@Tag("get")
@DisplayName("Get a reservation")
class GetReservationTest extends BaseTest {

    @Test
    @DisplayName("TC-GET-01: an existing reservation is returned as it was created")
    void returnsAnExistingReservation() {
        Response created = ReservationSteps.create(ReservationRequest.on(date));
        int id = created.path("id");
        Map<String, Object> createdBody = created.jsonPath().getMap("$");

        given()
            .spec(RequestSpecs.json())
            .pathParam("id", id)
        .when()
            .get(Endpoints.RESERVATION)
        .then()
            .statusCode(200)
            .contentType(ContentType.JSON)
            .body("$", equalTo(createdBody));
    }

    @Test
    @DisplayName("TC-GET-02: a cancelled reservation can still be read")
    void returnsACancelledReservation() {
        int id = ReservationSteps.create(ReservationRequest.on(date)).path("id");
        ReservationSteps.cancel(id);

        given()
            .spec(RequestSpecs.json())
            .pathParam("id", id)
        .when()
            .get(Endpoints.RESERVATION)
        .then()
            .statusCode(200)
            .contentType(ContentType.JSON)
            .body("id", equalTo(id))
            .body("status", equalTo("CANCELLED"));
    }

    @Test
    @DisplayName("TC-GET-03: an unknown id returns 404")
    void returns404ForAnUnknownId() {
        given()
            .spec(RequestSpecs.json())
            .pathParam("id", 999_999_999)
        .when()
            .get(Endpoints.RESERVATION)
        .then()
            .spec(ResponseSpecs.error(404))
            .body("fields", anEmptyMap());
    }

    @Test
    @DisplayName("TC-GET-04: an id that is not a number returns 400")
    void returns400ForAnIdThatIsNotANumber() {
        given()
            .spec(RequestSpecs.json())
            .pathParam("id", "abc")
        .when()
            .get(Endpoints.RESERVATION)
        .then()
            .spec(ResponseSpecs.fieldError(400, "id"));
    }
}
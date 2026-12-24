package api.tests.reservations;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.anEmptyMap;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.emptyString;
import static org.hamcrest.Matchers.equalTo;

import api.base.BaseTest;
import api.models.ReservationRequest;
import api.specs.Endpoints;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;
import api.utils.ReservationSteps;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("delete")
@DisplayName("Delete a reservation (v1 DELETE)")
class DeleteReservationTest extends BaseTest {

    @Test
    @DisplayName("TC-DEL-01: a deleted booking is kept in v2 as cancelled")
    void deletedBookingIsKeptAsCancelled() {
        int id = ReservationSteps.create(ReservationRequest.on(date)).path("id");

        given()
            .spec(RequestSpecs.json())
            .pathParam("id", id)
        .when()
            .delete(Endpoints.V1_RESERVATION)
        .then()
            .statusCode(204)
            .body(emptyString());

        given()
            .spec(RequestSpecs.json())
            .pathParam("id", id)
        .when()
            .get(Endpoints.RESERVATION)
        .then()
            .statusCode(200)
            .body("status", equalTo("CANCELLED"));

        given()
            .spec(RequestSpecs.json())
            .pathParam("id", id)
        .when()
            .get(Endpoints.HISTORY)
        .then()
            .statusCode(200)
            .body("type", contains("CREATED", "CANCELLED"))
            .body("channel", contains("API_V2", "API_V1"));
    }

    @Test
    @DisplayName("TC-DEL-02: deleting twice returns 404 the second time")
    void deletingTwiceReturns404() {
        int id = ReservationSteps.create(ReservationRequest.on(date)).path("id");

        given()
            .spec(RequestSpecs.json())
            .pathParam("id", id)
        .when()
            .delete(Endpoints.V1_RESERVATION)
        .then()
            .statusCode(204);

        given()
            .spec(RequestSpecs.json())
            .pathParam("id", id)
        .when()
            .delete(Endpoints.V1_RESERVATION)
        .then()
            .spec(ResponseSpecs.error(404))
            .body("fields", anEmptyMap());
    }

    @Test
    @DisplayName("TC-DEL-03: an unknown id returns 404")
    void returns404ForAnUnknownId() {
        given()
            .spec(RequestSpecs.json())
            .pathParam("id", 999_999_999)
        .when()
            .delete(Endpoints.V1_RESERVATION)
        .then()
            .spec(ResponseSpecs.error(404))
            .body("fields", anEmptyMap());
    }

    @Test
    @DisplayName("TC-DEL-04: v2 does not support DELETE")
    void v2DoesNotSupportDelete() {
        int id = ReservationSteps.create(ReservationRequest.on(date)).path("id");

        given()
            .spec(RequestSpecs.json())
            .pathParam("id", id)
        .when()
            .delete(Endpoints.RESERVATION)
        .then()
            .statusCode(405)
            .header("Allow", containsString("GET"));

        given()
            .spec(RequestSpecs.json())
            .pathParam("id", id)
        .when()
            .get(Endpoints.RESERVATION)
        .then()
            .statusCode(200)
            .body("status", equalTo("CONFIRMED"));
    }
}
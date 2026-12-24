package api.tests.reservations;

import java.util.HashMap;
import java.util.Map;

import static org.hamcrest.Matchers.anEmptyMap;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import api.base.BaseTest;
import api.models.ReservationRequest;
import api.specs.Endpoints;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;
import api.utils.ReservationSteps;
import static api.utils.Schemas.matchesSchema;
import static io.restassured.RestAssured.given;
import io.restassured.http.ContentType;
import io.restassured.response.Response;

@Tag("cancel")
@DisplayName("Cancel a reservation")
class CancelReservationTest extends BaseTest {

    @Test
    @DisplayName("TC-CANCEL-01: cancelling changes the status and nothing else")
    void cancelsAReservation() {
        Response created = ReservationSteps.create(ReservationRequest.on(date));
        int id = created.path("id");
        Map<String, Object> expected = new HashMap<>(created.jsonPath().getMap("$"));
        expected.put("status", "CANCELLED");

        given()
            .spec(RequestSpecs.json())
            .pathParam("id", id)
        .when()
            .post(Endpoints.CANCELLATION)
        .then()
            .statusCode(200)
            .contentType(ContentType.JSON)
            .body(matchesSchema("reservation"))
            .body("$", equalTo(expected));
    }

    @Test
    @DisplayName("TC-CANCEL-02: cancelling twice changes nothing the second time")
    void cancellingTwiceChangesNothing() {
        int id = ReservationSteps.create(ReservationRequest.on(date)).path("id");
        Map<String, Object> firstBody = ReservationSteps.cancel(id).jsonPath().getMap("$");

        given()
            .spec(RequestSpecs.json())
            .pathParam("id", id)
        .when()
            .post(Endpoints.CANCELLATION)
        .then()
            .statusCode(200)
            .body("$", equalTo(firstBody));

        given()
            .spec(RequestSpecs.json())
            .pathParam("id", id)
        .when()
            .get(Endpoints.HISTORY)
        .then()
            .statusCode(200)
            .body("type", contains("CREATED", "CANCELLED"));
    }

    @Test
    @DisplayName("TC-CANCEL-03: cancelling frees the table for someone else")
    void cancellingFreesTheTable() {
        int cancelled = ReservationSteps.create(ReservationRequest.on(date)).path("id");
        ReservationSteps.cancel(cancelled);

        given()
            .spec(RequestSpecs.withNewKey())
            .body(ReservationRequest.on(date))
        .when()
            .post(Endpoints.RESERVATIONS)
        .then()
            .statusCode(201)
            .body("id", not(equalTo(cancelled)))
            .body("status", equalTo("CONFIRMED"));
    }

    @Test
    @DisplayName("TC-CANCEL-04: an unknown id returns 404")
    void returns404ForAnUnknownId() {
        given()
            .spec(RequestSpecs.json())
            .pathParam("id", 999_999_999)
        .when()
            .post(Endpoints.CANCELLATION)
        .then()
            .spec(ResponseSpecs.error(404))
            .body("fields", anEmptyMap());
    }
}
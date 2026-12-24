package api.tests.reservations;

import java.util.Map;

import static org.hamcrest.Matchers.anEmptyMap;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import api.base.BaseTest;
import api.models.ReservationRequest;
import api.specs.Endpoints;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;
import api.utils.ReservationSteps;
import static io.restassured.RestAssured.given;
import io.restassured.http.ContentType;
import io.restassured.response.Response;

@Tag("update")
@DisplayName("Change a reservation (v1 PUT)")
class UpdateReservationTest extends BaseTest {

    @Test
    @DisplayName("TC-PUT-01: a moved booking shows its new time in v2")
    void movedBookingShowsInV2() {
        ReservationRequest moved = ReservationRequest.on(date).withTime("14:00");
        int id = ReservationSteps.create(ReservationRequest.on(date)).path("id");

        given()
            .spec(RequestSpecs.json())
            .pathParam("id", id)
            .body(moved)
        .when()
            .put(Endpoints.V1_RESERVATION)
        .then()
            .statusCode(200)
            .contentType(ContentType.JSON)
            .body("id", equalTo(id))
            .body("tableId", equalTo(moved.tableId()))
            .body("date", equalTo(moved.date()))
            .body("time", equalTo("14:00:00"))
            .body("partySize", equalTo(moved.partySize()))
            .body("guestName", equalTo(moved.guestName()))
            .body("phone", equalTo(moved.phone()));

        given()
            .spec(RequestSpecs.json())
            .pathParam("id", id)
        .when()
            .get(Endpoints.RESERVATION)
        .then()
            .statusCode(200)
            .body("time", equalTo("14:00:00"))
            .body("endsAt", equalTo(date + "T16:00:00"))
            .body("status", equalTo("CONFIRMED"));

        given()
            .spec(RequestSpecs.json())
            .pathParam("id", id)
        .when()
            .get(Endpoints.HISTORY)
        .then()
            .statusCode(200)
            .body("type", contains("CREATED", "UPDATED"))
            .body("channel", contains("API_V2", "API_V1"));
    }

    @Test
    @DisplayName("TC-PUT-02: moving a booking takes the new slot and frees the old one")
    void movingABookingMovesItsSlot() {
        ReservationRequest original = ReservationRequest.on(date);
        ReservationRequest moved = original.withTime("14:00");
        int id = ReservationSteps.create(original).path("id");

        given()
            .spec(RequestSpecs.json())
            .pathParam("id", id)
            .body(moved)
        .when()
            .put(Endpoints.V1_RESERVATION)
        .then()
            .statusCode(200);

        given()
            .spec(RequestSpecs.withNewKey())
            .body(moved)
        .when()
            .post(Endpoints.RESERVATIONS)
        .then()
            .spec(ResponseSpecs.error(409));

        given()
            .spec(RequestSpecs.withNewKey())
            .body(original)
        .when()
            .post(Endpoints.RESERVATIONS)
        .then()
            .statusCode(201);
    }

    @Test
    @DisplayName("TC-PUT-03: an invalid party size is refused and changes nothing")
    void refusesAnInvalidPartySize() {
        Response created = ReservationSteps.create(ReservationRequest.on(date));
        int id = created.path("id");

        given()
            .spec(RequestSpecs.json())
            .pathParam("id", id)
            .body(ReservationRequest.on(date).withPartySize(0))
        .when()
            .put(Endpoints.V1_RESERVATION)
        .then()
            .spec(ResponseSpecs.fieldError(400, "partySize"));

        assertUnchanged(created);
    }

    @Test
    @DisplayName("TC-PUT-04: an unknown id returns 404")
    void returns404ForAnUnknownId() {
        given()
            .spec(RequestSpecs.json())
            .pathParam("id", 999_999_999)
            .body(ReservationRequest.on(date))
        .when()
            .put(Endpoints.V1_RESERVATION)
        .then()
            .spec(ResponseSpecs.error(404))
            .body("fields", anEmptyMap());
    }

    @Test
    @DisplayName("TC-PUT-05: a cancelled booking cannot be changed")
    void returns404ForACancelledBooking() {
        int id = ReservationSteps.create(ReservationRequest.on(date)).path("id");
        ReservationSteps.cancel(id);

        given()
            .spec(RequestSpecs.json())
            .pathParam("id", id)
            .body(ReservationRequest.on(date))
        .when()
            .put(Endpoints.V1_RESERVATION)
        .then()
            .spec(ResponseSpecs.error(404))
            .body("fields", anEmptyMap());
    }

    @Test
    @DisplayName("TC-PUT-06: v2 does not support PUT")
    void v2DoesNotSupportPut() {
        Response created = ReservationSteps.create(ReservationRequest.on(date));
        int id = created.path("id");

        given()
            .spec(RequestSpecs.json())
            .pathParam("id", id)
            .body(ReservationRequest.on(date).withTime("14:00"))
        .when()
            .put(Endpoints.RESERVATION)
        .then()
            .statusCode(405)
            .header("Allow", containsString("GET"));

        assertUnchanged(created);
    }

    private static void assertUnchanged(Response created) {
        int id = created.path("id");
        Map<String, Object> createdBody = created.jsonPath().getMap("$");

        given()
            .spec(RequestSpecs.json())
            .pathParam("id", id)
        .when()
            .get(Endpoints.RESERVATION)
        .then()
            .statusCode(200)
            .body("$", equalTo(createdBody));
    }
}
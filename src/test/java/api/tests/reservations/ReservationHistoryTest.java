package api.tests.reservations;

import java.util.UUID;

import static org.hamcrest.Matchers.anEmptyMap;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.notNullValue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import api.base.BaseTest;
import api.models.ReservationRequest;
import api.specs.Endpoints;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;
import api.utils.ReservationSteps;
import static api.utils.Schemas.matchesListSchema;
import static io.restassured.RestAssured.given;
import io.restassured.http.ContentType;

@Tag("history")
@DisplayName("Reservation history")
class ReservationHistoryTest extends BaseTest {

    @Test
    @DisplayName("TC-HIST-01: a new reservation has one CREATED entry with its key")
    void newReservationHasOneCreatedEntry() {
        String key = UUID.randomUUID().toString();
        int id = ReservationSteps.create(key, ReservationRequest.on(date)).path("id");

        given()
            .spec(RequestSpecs.json())
            .pathParam("id", id)
        .when()
            .get(Endpoints.HISTORY)
        .then()
            .statusCode(200)
            .contentType(ContentType.JSON)
            .body("type", contains("CREATED"))
            .body("channel", contains("API_V2"))
            .body("idempotencyKey", contains(key))
            .body("at", everyItem(notNullValue()));
    }

    @Test
    @DisplayName("TC-HIST-02: entries are listed oldest first")
    void listsEntriesOldestFirst() {
        int id = ReservationSteps.create(ReservationRequest.on(date)).path("id");
        ReservationSteps.cancel(id);

        given()
            .spec(RequestSpecs.json())
            .pathParam("id", id)
        .when()
            .get(Endpoints.HISTORY)
        .then()
            .statusCode(200)
            .contentType(ContentType.JSON)
            .body(matchesListSchema("history-entry"))
            .body("type", contains("CREATED", "CANCELLED"))
            .body("channel", contains("API_V2", "API_V2"));
    }

    @Test
    @DisplayName("TC-HIST-03: an unknown id returns 404")
    void returns404ForAnUnknownId() {
        given()
            .spec(RequestSpecs.json())
            .pathParam("id", 999_999_999)
        .when()
            .get(Endpoints.HISTORY)
        .then()
            .spec(ResponseSpecs.error(404))
            .body("fields", anEmptyMap());
    }
}
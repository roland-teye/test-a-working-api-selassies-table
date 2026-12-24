package api.tests.reservations;

import java.util.Map;

import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import api.base.BaseTest;
import api.models.ReservationRequest;
import api.specs.Endpoints;
import api.specs.RequestSpecs;
import static api.utils.Schemas.matchesSchema;
import static io.restassured.RestAssured.given;
import io.restassured.http.ContentType;
import io.restassured.response.Response;

@Tag("create")
@DisplayName("Create a reservation")
class CreateReservationTest extends BaseTest {

    @Test
    @DisplayName("TC-CREATE-01: a free table is reserved")
    void reservesAFreeTable() {
        ReservationRequest request = ReservationRequest.on(date);

        given()
            .spec(RequestSpecs.withNewKey())
            .body(request)
        .when()
            .post(Endpoints.RESERVATIONS)
        .then()
            .statusCode(201)
            .contentType(ContentType.JSON)
            .header("Location", response -> endsWith("/api/v2/reservations/" + response.path("id")))
            .header("Idempotent-Replayed", nullValue())
            .body(matchesSchema("reservation"))
            .body("id", notNullValue())
            .body("tableId", equalTo(request.tableId()))
            .body("date", equalTo(request.date()))
            .body("time", equalTo("19:30:00"))
            .body("endsAt", equalTo(date + "T21:30:00"))
            .body("partySize", equalTo(request.partySize()))
            .body("guestName", equalTo(request.guestName()))
            .body("phone", equalTo(request.phone()))
            .body("status", equalTo("CONFIRMED"))
            .body("createdAt", notNullValue());
    }

    @Test
    @DisplayName("TC-CREATE-02: the Location header leads to the new reservation")
    void locationLeadsToTheNewReservation() {
        Response created =
            given()
                .spec(RequestSpecs.withNewKey())
                .body(ReservationRequest.on(date))
            .when()
                .post(Endpoints.RESERVATIONS)
            .then()
                .statusCode(201)
                .extract().response();
        Map<String, Object> createdBody = created.jsonPath().getMap("$");

        given()
            .spec(RequestSpecs.json())
        .when()
            .get(created.header("Location"))
        .then()
            .statusCode(200)
            .body("$", equalTo(createdBody));
    }

    @Test
    @DisplayName("TC-CREATE-03: a party that fills the table is accepted")
    void acceptsAPartyThatFillsTheTable() {
        given()
            .spec(RequestSpecs.withNewKey())
            .body(ReservationRequest.on(date).withPartySize(4))
        .when()
            .post(Endpoints.RESERVATIONS)
        .then()
            .statusCode(201)
            .body("partySize", equalTo(4));
    }

    @Test
    @DisplayName("TC-CREATE-04: the first seating time is accepted")
    void acceptsTheFirstSeatingTime() {
        given()
            .spec(RequestSpecs.withNewKey())
            .body(ReservationRequest.on(date).withTime("12:00"))
        .when()
            .post(Endpoints.RESERVATIONS)
        .then()
            .statusCode(201)
            .body("time", equalTo("12:00:00"));
    }

    @Test
    @DisplayName("TC-CREATE-05: the last seating time is accepted and ends the next day")
    void acceptsTheLastSeatingTime() {
        given()
            .spec(RequestSpecs.withNewKey())
            .body(ReservationRequest.on(date).withTime("23:30"))
        .when()
            .post(Endpoints.RESERVATIONS)
        .then()
            .statusCode(201)
            .body("time", equalTo("23:30:00"))
            .body("endsAt", equalTo(date.plusDays(1) + "T01:30:00"));
    }

    @Test
    @DisplayName("TC-CREATE-06: a guest name of 100 characters is accepted")
    void acceptsTheLongestGuestName() {
        String longestName = "A".repeat(100);

        given()
            .spec(RequestSpecs.withNewKey())
            .body(ReservationRequest.on(date).withGuestName(longestName))
        .when()
            .post(Endpoints.RESERVATIONS)
        .then()
            .statusCode(201)
            .body("guestName", equalTo(longestName));
    }

    @Test
    @DisplayName("TC-CREATE-07: a phone number in international format is accepted")
    void acceptsAnInternationalPhoneNumber() {
        given()
            .spec(RequestSpecs.withNewKey())
            .body(ReservationRequest.on(date).withPhone("+233209988776"))
        .when()
            .post(Endpoints.RESERVATIONS)
        .then()
            .statusCode(201)
            .body("phone", equalTo("+233209988776"));
    }
}
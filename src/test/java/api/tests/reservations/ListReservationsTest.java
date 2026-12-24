package api.tests.reservations;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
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

@Tag("list")
@DisplayName("List reservations")
class ListReservationsTest extends BaseTest {

    @Test
    @DisplayName("TC-LIST-01: a date returns its reservations in time order")
    void returnsReservationsForADateInTimeOrder() {
        ReservationRequest request = ReservationRequest.on(date);
        int later = ReservationSteps.create(request.withTime("21:00")).path("id");
        int earlier = ReservationSteps.create(request.withTableId(2).withTime("19:00")).path("id");

        given()
            .spec(RequestSpecs.json())
            .queryParam("date", date.toString())
        .when()
            .get(Endpoints.RESERVATIONS)
        .then()
            .statusCode(200)
            .contentType(ContentType.JSON)
            .body(matchesListSchema("reservation"))
            .body("id", contains(earlier, later))
            .body("date", everyItem(equalTo(date.toString())));
    }

    @Test
    @DisplayName("TC-LIST-02: date and status together return only the match")
    void filtersByDateAndStatus() {
        ReservationRequest request = ReservationRequest.on(date);
        ReservationSteps.create(request.withTableId(2));
        int cancelled = ReservationSteps.create(request).path("id");
        ReservationSteps.cancel(cancelled);

        given()
            .spec(RequestSpecs.json())
            .queryParam("date", date.toString())
            .queryParam("status", "CANCELLED")
        .when()
            .get(Endpoints.RESERVATIONS)
        .then()
            .statusCode(200)
            .contentType(ContentType.JSON)
            .body("id", contains(cancelled))
            .body("status", contains("CANCELLED"));
    }

    @Test
    @DisplayName("TC-LIST-06: no filters returns every reservation")
    void returnsEveryReservationWithoutFilters() {
        int id = ReservationSteps.create(ReservationRequest.on(date)).path("id");

        given()
            .spec(RequestSpecs.json())
        .when()
            .get(Endpoints.RESERVATIONS)
        .then()
            .statusCode(200)
            .contentType(ContentType.JSON)
            .body("id", hasItem(id));
    }

    @Test
    @DisplayName("TC-LIST-03: a date with no bookings returns an empty list")
    void returnsAnEmptyListForADateWithNoBookings() {
        given()
            .spec(RequestSpecs.json())
            .queryParam("date", date.toString())
        .when()
            .get(Endpoints.RESERVATIONS)
        .then()
            .statusCode(200)
            .contentType(ContentType.JSON)
            .body("$", hasSize(0));
    }

    @Test
    @DisplayName("TC-LIST-04: a date in the wrong format returns 400")
    void returns400ForADateInTheWrongFormat() {
        given()
            .spec(RequestSpecs.json())
            .queryParam("date", "24-12-2030")
        .when()
            .get(Endpoints.RESERVATIONS)
        .then()
            .spec(ResponseSpecs.fieldError(400, "date"));
    }

    @Test
    @DisplayName("TC-LIST-05: an unknown status returns 400")
    void returns400ForAnUnknownStatus() {
        given()
            .spec(RequestSpecs.json())
            .queryParam("status", "SEATED")
        .when()
            .get(Endpoints.RESERVATIONS)
        .then()
            .spec(ResponseSpecs.fieldError(400, "status"));
    }
}
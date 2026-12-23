package api.tests.reservations;

import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import api.base.BaseTest;
import api.specs.Endpoints;
import api.specs.RequestSpecs;
import static io.restassured.RestAssured.given;
import io.restassured.http.ContentType;

@Tag("list")
@DisplayName("List reservations")
class ListReservationsTest extends BaseTest {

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
            .statusCode(400)
            .contentType(ContentType.JSON)
            .body("timestamp", notNullValue())
            .body("status", equalTo(400))
            .body("error", equalTo("Bad Request"))
            .body("message", notNullValue())
            .body("fields.date", notNullValue());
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
            .statusCode(400)
            .contentType(ContentType.JSON)
            .body("timestamp", notNullValue())
            .body("status", equalTo(400))
            .body("error", equalTo("Bad Request"))
            .body("message", notNullValue())
            .body("fields.status", notNullValue());
    }
}
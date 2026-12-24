package api.tests.availability;

import static org.hamcrest.Matchers.aMapWithSize;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.hasSize;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import api.base.BaseTest;
import api.models.ReservationRequest;
import api.specs.Endpoints;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;
import api.utils.ReservationSteps;
import static api.utils.Schemas.matchesListSchema;
import static io.restassured.RestAssured.given;
import io.restassured.http.ContentType;

@Tag("availability")
@DisplayName("Find free tables")
class AvailabilityTest extends BaseTest {

    @Test
    @DisplayName("TC-AVAIL-01: tables that fit the party are listed, smallest first")
    void listsTablesThatFitSmallestFirst() {
        given()
            .spec(RequestSpecs.json())
            .queryParams("date", date.toString(), "time", "19:30", "partySize", 3)
        .when()
            .get(Endpoints.AVAILABILITY)
        .then()
            .statusCode(200)
            .contentType(ContentType.JSON)
            .body(matchesListSchema("available-table"))
            .body("tableId", contains(2, 3, 4))
            .body("label", contains("T2", "T3", "T4"))
            .body("seats", contains(4, 4, 6))
            .body("area", contains("Main floor", "Main floor", "Terrace"))
            .body("seatingEndsAt", everyItem(equalTo(date + "T21:30:00")));
    }

    @Test
    @DisplayName("TC-AVAIL-02: a party of 6 is offered only the largest table")
    void offersOnlyTheLargestTableToAPartyOfSix() {
        given()
            .spec(RequestSpecs.json())
            .queryParams("date", date.toString(), "time", "19:30", "partySize", 6)
        .when()
            .get(Endpoints.AVAILABILITY)
        .then()
            .statusCode(200)
            .body("tableId", contains(4));
    }

    @Test
    @DisplayName("TC-AVAIL-03: a party too big for every table gets an empty list")
    void returnsAnEmptyListWhenNoTableIsBigEnough() {
        given()
            .spec(RequestSpecs.json())
            .queryParams("date", date.toString(), "time", "19:30", "partySize", 7)
        .when()
            .get(Endpoints.AVAILABILITY)
        .then()
            .statusCode(200)
            .contentType(ContentType.JSON)
            .body("$", hasSize(0));
    }

    @Test
    @DisplayName("TC-AVAIL-04: a table booked for an overlapping time is left out")
    void leavesOutABookedTable() {
        ReservationSteps.create(ReservationRequest.on(date));

        given()
            .spec(RequestSpecs.json())
            .queryParams("date", date.toString(), "time", "20:00", "partySize", 3)
        .when()
            .get(Endpoints.AVAILABILITY)
        .then()
            .statusCode(200)
            .body("tableId", contains(2, 4));
    }

    @Test
    @DisplayName("TC-AVAIL-05: a cancelled table is offered again")
    void offersACancelledTableAgain() {
        int id = ReservationSteps.create(ReservationRequest.on(date)).path("id");
        ReservationSteps.cancel(id);

        given()
            .spec(RequestSpecs.json())
            .queryParams("date", date.toString(), "time", "20:00", "partySize", 3)
        .when()
            .get(Endpoints.AVAILABILITY)
        .then()
            .statusCode(200)
            .body("tableId", contains(2, 3, 4));
    }

    @Test
    @DisplayName("TC-AVAIL-06: missing parameters are all named")
    void namesEveryMissingParameter() {
        given()
            .spec(RequestSpecs.json())
        .when()
            .get(Endpoints.AVAILABILITY)
        .then()
            .spec(ResponseSpecs.error(400))
            .body("fields", aMapWithSize(3))
            .body("fields", hasKey("date"))
            .body("fields", hasKey("time"))
            .body("fields", hasKey("partySize"));
    }

    @Test
    @DisplayName("TC-AVAIL-07: a time in the wrong format returns 400")
    void refusesATimeInTheWrongFormat() {
        given()
            .spec(RequestSpecs.json())
            .queryParams("date", date.toString(), "time", "7pm", "partySize", 3)
        .when()
            .get(Endpoints.AVAILABILITY)
        .then()
            .spec(ResponseSpecs.fieldError(400, "time"));
    }

    @ParameterizedTest(name = "TC-AVAIL-08: a party of {0} is refused")
    @ValueSource(ints = {0, 21})
    @DisplayName("A party size outside 1 to 20 is refused")
    void refusesAPartySizeOutsideTheLimits(int partySize) {
        given()
            .spec(RequestSpecs.json())
            .queryParams("date", date.toString(), "time", "19:30", "partySize", partySize)
        .when()
            .get(Endpoints.AVAILABILITY)
        .then()
            .spec(ResponseSpecs.fieldError(400, "partySize"));
    }

    @Test
    @DisplayName("TC-AVAIL-09: a date in the past returns 422")
    void refusesADateInThePast() {
        given()
            .spec(RequestSpecs.json())
            .queryParams("date", "2020-01-01", "time", "19:30", "partySize", 3)
        .when()
            .get(Endpoints.AVAILABILITY)
        .then()
            .spec(ResponseSpecs.fieldError(422, "date"));
    }

    @Test
    @DisplayName("TC-AVAIL-10: a time before the first seating returns 422")
    void refusesATimeBeforeTheFirstSeating() {
        given()
            .spec(RequestSpecs.json())
            .queryParams("date", date.toString(), "time", "11:59", "partySize", 3)
        .when()
            .get(Endpoints.AVAILABILITY)
        .then()
            .spec(ResponseSpecs.fieldError(422, "time"));
    }
}
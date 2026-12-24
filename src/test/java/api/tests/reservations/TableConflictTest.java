package api.tests.reservations;

import java.util.List;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.anEmptyMap;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import api.base.BaseTest;
import api.models.ReservationRequest;
import api.specs.Endpoints;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;
import api.utils.ReservationBook;
import api.utils.ReservationSteps;
import api.utils.Simultaneous;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import static io.restassured.RestAssured.given;
import io.restassured.response.Response;

@Tag("critical")
@DisplayName("Table conflicts")
@Severity(SeverityLevel.BLOCKER)
class TableConflictTest extends BaseTest {

    @Test
    @DisplayName("TC-CONF-01: a table already taken for the slot is refused")
    void refusesATableAlreadyTakenForTheSlot() {
        ReservationRequest request = ReservationRequest.on(date);
        int existing = ReservationSteps.create(request.withGuestName("Kofi Mensah")).path("id");

        given()
            .spec(RequestSpecs.withNewKey())
            .body(request)
        .when()
            .post(Endpoints.RESERVATIONS)
        .then()
            .spec(ResponseSpecs.error(409))
            .body("fields", anEmptyMap())
            .body("details.tableId", equalTo(request.tableId()))
            .body("details.date", equalTo(request.date()))
            .body("details.time", equalTo(request.time()))
            .body("details.partySize", equalTo(request.partySize()));

        assertThat("only the first reservation is stored", ReservationBook.idsOn(date), contains(existing));
    }

    // Table 3 is taken from 19:30 to 21:30.
    @ParameterizedTest(name = "{0}: {1}", quoteTextArguments = false)
    @CsvSource({
        "TC-CONF-02, starts one minute before the other ends, 21:29",
        "TC-CONF-04, ends one minute after the other starts,  17:31"
    })
    @DisplayName("A booking that overlaps by one minute is refused")
    void refusesAnOverlapOfOneMinute(String id, String scenario, String time) {
        ReservationRequest request = ReservationRequest.on(date).withTime(time);
        int existing = ReservationSteps.create(ReservationRequest.on(date)).path("id");

        given()
            .spec(RequestSpecs.withNewKey())
            .body(ReservationRequest.on(date).withTime(time))
        .when()
            .post(Endpoints.RESERVATIONS)
        .then()
            .spec(ResponseSpecs.error(409))
            .body("fields", anEmptyMap())
            .body("details.tableId", equalTo(request.tableId()))
            .body("details.date", equalTo(request.date()))
            .body("details.time", equalTo(request.time()))
            .body("details.partySize", equalTo(request.partySize()));

        assertThat("only the first reservation is stored", ReservationBook.idsOn(date), contains(existing));
    }

    @ParameterizedTest(name = "{0}: {1}", quoteTextArguments = false)
    @CsvSource({
        "TC-CONF-03, starts exactly when the other ends, 21:30",
        "TC-CONF-05, ends exactly when the other starts, 17:30"
    })
    @DisplayName("Back-to-back bookings are accepted")
    void acceptsBackToBackBookings(String id, String scenario, String time) {
        ReservationSteps.create(ReservationRequest.on(date));

        given()
            .spec(RequestSpecs.withNewKey())
            .body(ReservationRequest.on(date).withTime(time))
        .when()
            .post(Endpoints.RESERVATIONS)
        .then()
            .statusCode(201)
            .body("time", equalTo(time + ":00"));

        assertThat("both reservations are stored", ReservationBook.idsOn(date), hasSize(2));
    }

    @Test
    @DisplayName("TC-CONF-06: a different table at the same time is accepted")
    void acceptsADifferentTableAtTheSameTime() {
        ReservationSteps.create(ReservationRequest.on(date));

        given()
            .spec(RequestSpecs.withNewKey())
            .body(ReservationRequest.on(date).withTableId(2))
        .when()
            .post(Endpoints.RESERVATIONS)
        .then()
            .statusCode(201)
            .body("tableId", equalTo(2));
    }

    @Test
    @DisplayName("TC-CONF-07: an overlap that crosses midnight is refused")
    void refusesAnOverlapAcrossMidnight() {
        int existing = ReservationSteps.create(ReservationRequest.on(date).withTime("23:00")).path("id");

        given()
            .spec(RequestSpecs.withNewKey())
            .body(ReservationRequest.on(date).withTime("23:30"))
        .when()
            .post(Endpoints.RESERVATIONS)
        .then()
            .spec(ResponseSpecs.error(409));

        assertThat("only the first reservation is stored", ReservationBook.idsOn(date), contains(existing));
    }

    @Test
    @DisplayName("TC-CONF-08: eight diners at the same moment, only one gets the table")
    void onlyOneOfEightSimultaneousDinersGetsTheTable() {
        List<Response> responses = Simultaneous.send(8, () ->
            given()
                .spec(RequestSpecs.withNewKey())
                .body(ReservationRequest.on(date))
            .when()
                .post(Endpoints.RESERVATIONS));

        List<Integer> statuses = responses.stream().map(Response::statusCode).sorted().toList();
        assertThat("one 201 and seven 409", statuses, contains(201, 409, 409, 409, 409, 409, 409, 409));

        assertThat("only one reservation is stored", ReservationBook.idsOn(date), hasSize(1));
    }
}
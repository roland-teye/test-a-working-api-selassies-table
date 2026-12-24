package api.tests.reservations;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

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
@DisplayName("Retry safety")
@Severity(SeverityLevel.BLOCKER)
class RetrySafetyTest extends BaseTest {

    private final String key = UUID.randomUUID().toString();

    @Test
    @DisplayName("TC-RETRY-01: a repeated create returns the original reservation and adds nothing")
    void repeatedCreateReturnsTheOriginalReservation() {
        ReservationRequest request = ReservationRequest.on(date);
        Response first = ReservationSteps.create(key, request);
        int id = first.path("id");
        Map<String, Object> firstBody = first.jsonPath().getMap("$");

        given()
            .spec(RequestSpecs.withKey(key))
            .body(request)
        .when()
            .post(Endpoints.RESERVATIONS)
        .then()
            .statusCode(201)
            .header("Idempotent-Replayed", equalTo("true"))
            .header("Location", equalTo(first.header("Location")))
            .body("$", equalTo(firstBody));

        assertThat("the first response is not a replay", first.header("Idempotent-Replayed"), nullValue());
        assertThat("only one reservation is stored", ReservationBook.idsOn(date), contains(id));

        given()
            .spec(RequestSpecs.json())
            .pathParam("id", id)
        .when()
            .get(Endpoints.HISTORY)
        .then()
            .statusCode(200)
            .body("type", contains("CREATED"));
    }

    @Test
    @DisplayName("TC-RETRY-02: a key reused for a different booking is refused")
    void refusesAKeyReusedForADifferentBooking() {
        int id = ReservationSteps.create(key, ReservationRequest.on(date)).path("id");

        given()
            .spec(RequestSpecs.withKey(key))
            .body(ReservationRequest.on(date).withPartySize(2))
        .when()
            .post(Endpoints.RESERVATIONS)
        .then()
            .spec(ResponseSpecs.fieldError(422, "Idempotency-Key"));

        assertThat("only one reservation is stored", ReservationBook.idsOn(date), contains(id));
    }

    @Test
    @DisplayName("TC-RETRY-03: the same key in upper case is still a retry")
    void treatsAnUpperCaseKeyAsTheSameKey() {
        ReservationRequest request = ReservationRequest.on(date);
        Response first = ReservationSteps.create(key, request);

        given()
            .spec(RequestSpecs.withKey(key.toUpperCase()))
            .body(request)
        .when()
            .post(Endpoints.RESERVATIONS)
        .then()
            .spec(ResponseSpecs.replayOf(first));
    }

    @Test
    @DisplayName("TC-RETRY-04: the same booking written differently is still a retry")
    void treatsTheSameBookingWrittenDifferentlyAsARetry() {
        ReservationRequest request = ReservationRequest.on(date);
        Response first = ReservationSteps.create(key, request);

        given()
            .spec(RequestSpecs.withKey(key))
            .body(request.withTime("19:30:00").withGuestName("  " + request.guestName() + "  "))
        .when()
            .post(Endpoints.RESERVATIONS)
        .then()
            .spec(ResponseSpecs.replayOf(first));
    }

    @Test
    @DisplayName("TC-RETRY-05: eight retries at the same moment make one reservation")
    void simultaneousRetriesMakeOneReservation() {
        List<Response> responses = Simultaneous.send(8, () ->
            given()
                .spec(RequestSpecs.withKey(key))
                .body(ReservationRequest.on(date))
            .when()
                .post(Endpoints.RESERVATIONS));

        List<Integer> statuses = responses.stream().map(Response::statusCode).toList();
        assertThat("every request succeeds", statuses, everyItem(equalTo(201)));

        Set<Integer> ids = responses.stream()
                .map(response -> response.jsonPath().getInt("id"))
                .collect(Collectors.toSet());
        assertThat("every response has the same id", ids, hasSize(1));

        long replays = responses.stream()
                .filter(response -> "true".equals(response.header("Idempotent-Replayed")))
                .count();
        assertThat("all but one are replays", replays, equalTo(7L));

        assertThat("only one reservation is stored", ReservationBook.idsOn(date), hasSize(1));
    }

    @Test
    @DisplayName("TC-RETRY-06: a retry after cancellation does not book the table again")
    void retryAfterCancellationDoesNotBookAgain() {
        ReservationRequest request = ReservationRequest.on(date);
        Response first = ReservationSteps.create(key, request);
        int id = first.path("id");
        ReservationSteps.cancel(id);

        given()
            .spec(RequestSpecs.withKey(key))
            .body(request)
        .when()
            .post(Endpoints.RESERVATIONS)
        .then()
            .spec(ResponseSpecs.replayOf(first));

        given()
            .spec(RequestSpecs.json())
            .pathParam("id", id)
        .when()
            .get(Endpoints.RESERVATION)
        .then()
            .statusCode(200)
            .body("status", equalTo("CANCELLED"));

        assertThat("only one reservation is stored", ReservationBook.idsOn(date), contains(id));
    }

    @Test
    @DisplayName("TC-RETRY-07: a refused request does not use up its key")
    void refusedRequestDoesNotUseUpItsKey() {
        ReservationRequest request = ReservationRequest.on(date);
        int otherDiner = ReservationSteps.create(request.withGuestName("Kofi Mensah")).path("id");

        given()
            .spec(RequestSpecs.withKey(key))
            .body(request)
        .when()
            .post(Endpoints.RESERVATIONS)
        .then()
            .spec(ResponseSpecs.error(409));

        ReservationSteps.cancel(otherDiner);

        given()
            .spec(RequestSpecs.withKey(key))
            .body(request)
        .when()
            .post(Endpoints.RESERVATIONS)
        .then()
            .statusCode(201)
            .header("Idempotent-Replayed", nullValue())
            .body("guestName", equalTo(request.guestName()));
    }
}
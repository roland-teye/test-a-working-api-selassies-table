package api.tests.reservations;

import java.util.Map;
import java.util.stream.Stream;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.aMapWithSize;
import static org.hamcrest.Matchers.anEmptyMap;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasKey;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import api.base.BaseTest;
import api.models.InvalidReservationCase;
import api.models.ReservationRequest;
import api.specs.Endpoints;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;
import api.utils.ReservationBook;
import api.utils.TestDataReader;
import static io.restassured.RestAssured.given;

@Tag("create")
@DisplayName("Refuse an invalid reservation")
class InvalidReservationTest extends BaseTest {

    static Stream<InvalidReservationCase> invalidReservations() {
        return TestDataReader.fromJson("/config/testdata/invalid-reservations.json", InvalidReservationCase.class);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidReservations")
    @DisplayName("One invalid value is refused and named")
    void refusesOneInvalidValue(InvalidReservationCase testCase) {
        given()
            .spec(RequestSpecs.withNewKey())
            .body(ReservationRequest.on(date).replacing(testCase.change()))
        .when()
            .post(Endpoints.RESERVATIONS)
        .then()
            .spec(ResponseSpecs.fieldError(testCase.status(), testCase.field()));

        assertThat("nothing was booked", ReservationBook.idsOn(date), empty());
    }

    @Test
    @DisplayName("TC-INPUT-01: an empty body names all six fields")
    void namesEveryMissingField() {
        given()
            .spec(RequestSpecs.withNewKey())
            .body("{}")
        .when()
            .post(Endpoints.RESERVATIONS)
        .then()
            .spec(ResponseSpecs.error(400))
            .body("fields", aMapWithSize(6))
            .body("fields", hasKey("tableId"))
            .body("fields", hasKey("date"))
            .body("fields", hasKey("time"))
            .body("fields", hasKey("partySize"))
            .body("fields", hasKey("guestName"))
            .body("fields", hasKey("phone"));
    }

    @Test
    @DisplayName("TC-INPUT-07: malformed JSON returns 400")
    void refusesMalformedJson() {
        given()
            .spec(RequestSpecs.withNewKey())
            .body("{not json")
        .when()
            .post(Endpoints.RESERVATIONS)
        .then()
            .spec(ResponseSpecs.error(400))
            .body("fields", anEmptyMap());
    }

    @Test
    @DisplayName("TC-INPUT-08: a date in the wrong format returns 400")
    void refusesADateInTheWrongFormat() {
        given()
            .spec(RequestSpecs.withNewKey())
            .body(ReservationRequest.on(date).replacing(Map.of("date", "24-12-2030")))
        .when()
            .post(Endpoints.RESERVATIONS)
        .then()
            .spec(ResponseSpecs.error(400))
            .body("fields", anEmptyMap());
    }

    @Test
    @DisplayName("TC-INPUT-09: a missing idempotency key returns 400")
    void refusesAMissingKey() {
        given()
            .spec(RequestSpecs.json())
            .body(ReservationRequest.on(date))
        .when()
            .post(Endpoints.RESERVATIONS)
        .then()
            .spec(ResponseSpecs.fieldError(400, "Idempotency-Key"));

        assertThat("nothing was booked", ReservationBook.idsOn(date), empty());
    }

    @Test
    @DisplayName("TC-INPUT-10: a key that is not a UUID returns 400")
    void refusesAKeyThatIsNotAUuid() {
        given()
            .spec(RequestSpecs.withKey("abc"))
            .body(ReservationRequest.on(date))
        .when()
            .post(Endpoints.RESERVATIONS)
        .then()
            .spec(ResponseSpecs.fieldError(400, "Idempotency-Key"));

        assertThat("nothing was booked", ReservationBook.idsOn(date), empty());
    }
}
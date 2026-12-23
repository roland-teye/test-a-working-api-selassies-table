package api.tests.reservations;

import static org.hamcrest.Matchers.anEmptyMap;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import api.base.BaseTest;
import api.specs.Endpoints;
import api.specs.RequestSpecs;
import static io.restassured.RestAssured.given;
import io.restassured.http.ContentType;

@Tag("get")
@DisplayName("Get a reservation")
class GetReservationTest extends BaseTest {

    @Test
    @DisplayName("TC-GET-03: an unknown id returns 404")
    void returns404ForAnUnknownId() {
        given()
            .spec(RequestSpecs.json())
            .pathParam("id", 999_999_999)
        .when()
            .get(Endpoints.RESERVATION)
        .then()
            .statusCode(404)
            .contentType(ContentType.JSON)
            .body("timestamp", notNullValue())
            .body("status", equalTo(404))
            .body("error", equalTo("Not Found"))
            .body("message", notNullValue())
            .body("fields", anEmptyMap());
    }

    @Test
    @DisplayName("TC-GET-04: an id that is not a number returns 400")
    void returns400ForAnIdThatIsNotANumber() {
        given()
            .spec(RequestSpecs.json())
            .pathParam("id", "abc")
        .when()
            .get(Endpoints.RESERVATION)
        .then()
            .statusCode(400)
            .contentType(ContentType.JSON)
            .body("timestamp", notNullValue())
            .body("status", equalTo(400))
            .body("error", equalTo("Bad Request"))
            .body("message", notNullValue())
            .body("fields.id", notNullValue());
    }
}
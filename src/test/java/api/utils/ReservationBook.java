package api.utils;

import static io.restassured.RestAssured.given;

import api.specs.Endpoints;
import api.specs.RequestSpecs;
import java.time.LocalDate;
import java.util.List;

/** Looks up what the API has really stored. */
public final class ReservationBook {

    private ReservationBook() {}

    /** The ids of every reservation on the date, whatever its status. */
    public static List<Integer> idsOn(LocalDate date) {
        return given()
                .spec(RequestSpecs.json())
                .queryParam("date", date.toString())
            .when()
                .get(Endpoints.RESERVATIONS)
            .then()
                .statusCode(200)
                .extract().jsonPath().getList("id", Integer.class);
    }
}
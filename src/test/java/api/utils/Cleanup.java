package api.utils;

import java.time.LocalDate;
import java.util.List;

import api.specs.Endpoints;
import api.specs.RequestSpecs;
import static io.restassured.RestAssured.given;

public final class Cleanup {

    private Cleanup() {}

    public static void cancelReservationsOn(LocalDate date) {
        List<Integer> ids =
            given()
                .spec(RequestSpecs.json())
                .queryParam("date", date.toString())
                .queryParam("status", "CONFIRMED")
            .when()
                .get(Endpoints.RESERVATIONS)
            .then()
                .statusCode(200)
                .extract().jsonPath().getList("id", Integer.class);

        for (Integer id : ids) {
            ReservationSteps.cancel(id);
        }
    }
}
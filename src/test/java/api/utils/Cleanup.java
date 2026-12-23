package api.utils;

import static io.restassured.RestAssured.given;

import api.specs.Endpoints;
import api.specs.RequestSpecs;
import java.time.LocalDate;
import java.util.List;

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
            given()
                .spec(RequestSpecs.json())
                .pathParam("id", id)
            .when()
                .post(Endpoints.CANCELLATION)
            .then()
                .statusCode(200);
        }
    }
}
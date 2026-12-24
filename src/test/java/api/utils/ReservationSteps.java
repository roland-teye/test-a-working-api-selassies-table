package api.utils;

import java.util.UUID;

import api.models.ReservationRequest;
import api.specs.Endpoints;
import api.specs.RequestSpecs;
import static io.restassured.RestAssured.given;
import io.restassured.response.Response;

/** Setup steps that tests use to reach their starting state. */
public final class ReservationSteps {

    private ReservationSteps() {}

    public static Response create(ReservationRequest request) {
        return create(UUID.randomUUID().toString(), request);
    }

    public static Response create(String idempotencyKey, ReservationRequest request) {
        return given()
                .spec(RequestSpecs.withKey(idempotencyKey))
                .body(request)
            .when()
                .post(Endpoints.RESERVATIONS)
            .then()
                .statusCode(201)
                .extract().response();
    }

    public static Response cancel(int id) {
        return given()
                .spec(RequestSpecs.json())
                .pathParam("id", id)
            .when()
                .post(Endpoints.CANCELLATION)
            .then()
                .statusCode(200)
                .extract().response();
    }
}
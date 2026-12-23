package api.specs;

import static org.hamcrest.Matchers.aMapWithSize;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.notNullValue;

import io.restassured.builder.ResponseSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.ResponseSpecification;

public final class ResponseSpecs {

    private ResponseSpecs() {}

    /** The error body every documented error shares. */
    public static ResponseSpecification error(int status) {
        return new ResponseSpecBuilder()
                .expectStatusCode(status)
                .expectContentType(ContentType.JSON)
                .expectBody("timestamp", notNullValue())
                .expectBody("status", equalTo(status))
                .expectBody("error", equalTo(reason(status)))
                .expectBody("message", notNullValue())
                .expectBody("fields", notNullValue())
                .build();
    }

    /** An error that blames exactly one field or header. */
    public static ResponseSpecification fieldError(int status, String field) {
        return new ResponseSpecBuilder()
                .addResponseSpecification(error(status))
                .expectBody("fields", aMapWithSize(1))
                .expectBody("fields", hasKey(field))
                .build();
    }

    private static String reason(int status) {
        return switch (status) {
            case 400 -> "Bad Request";
            case 404 -> "Not Found";
            case 409 -> "Conflict";
            case 422 -> "Unprocessable Content";
            default -> throw new IllegalArgumentException("Not a documented error status: " + status);
        };
    }

    public static ResponseSpecification replayOf(Response first) {
        return new ResponseSpecBuilder()
                .expectStatusCode(201)
                .expectHeader("Idempotent-Replayed", "true")
                .expectHeader("Location", first.header("Location"))
                .expectBody("$", equalTo(first.jsonPath().getMap("$")))
                .build();
    }
}
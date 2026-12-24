package api.specs;

import java.util.UUID;

import api.utils.Config;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;

public final class RequestSpecs {

    private RequestSpecs() {}

    public static RequestSpecification json() {
        return new RequestSpecBuilder()
                .setBaseUri(Config.baseUrl())
                .setContentType(ContentType.JSON)
                .setAccept(ContentType.JSON)
                .addFilter(new AllureRestAssured())
                .build();
    }

    public static RequestSpecification withKey(String idempotencyKey) {
        return new RequestSpecBuilder()
                .addRequestSpecification(json())
                .addHeader("Idempotency-Key", idempotencyKey)
                .build();
    }

    public static RequestSpecification withNewKey() {
        return withKey(UUID.randomUUID().toString());
    }
}
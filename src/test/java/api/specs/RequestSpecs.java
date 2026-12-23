package api.specs;

import api.utils.Config;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import java.util.UUID;

public final class RequestSpecs {

    private RequestSpecs() {}

    public static RequestSpecification json() {
        return new RequestSpecBuilder()
                .setBaseUri(Config.baseUrl())
                .setContentType(ContentType.JSON)
                .setAccept(ContentType.JSON)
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
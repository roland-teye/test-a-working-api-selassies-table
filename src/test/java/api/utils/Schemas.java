package api.utils;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

import org.hamcrest.Matcher;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchema;

public final class Schemas {

    private Schemas() {}

    public static Matcher<?> matchesSchema(String name) {
        return matchesJsonSchema(read(name));
    }

    public static Matcher<?> matchesListSchema(String name) {
        return matchesJsonSchema("{\"type\": \"array\", \"minItems\": 1, \"items\": " + read(name) + "}");
    }

    private static String read(String name) {
        String path = "/schemas/" + name + ".json";
        try (InputStream file = Schemas.class.getResourceAsStream(path)) {
            if (file == null) {
                throw new IllegalStateException("Missing schema file " + path);
            }
            return new String(file.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
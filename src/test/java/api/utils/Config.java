package api.utils;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Properties;

public final class Config {

    private static final Properties DEFAULTS = load("/config/application.properties");

    private Config() {}

    public static String baseUrl() {
        String fromEnvironment = System.getenv("API_BASE_URL");
        if (fromEnvironment != null && !fromEnvironment.isBlank()) {
            return fromEnvironment;
        }
        return DEFAULTS.getProperty("base.url");
    }

    private static Properties load(String path) {
        try (InputStream file = Config.class.getResourceAsStream(path)) {
            if (file == null) {
                throw new IllegalStateException("Missing settings file " + path);
            }
            Properties properties = new Properties();
            properties.load(file);
            return properties;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
package api.utils;

import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.stream.Stream;

public final class TestDataReader {

    private static final ObjectMapper JSON = new ObjectMapper();

    private TestDataReader() {}

    /** Reads a JSON array from src/test/resources, turning each item into the given type. */
    public static <T> Stream<T> fromJson(String path, Class<T> type) {
        try (InputStream file = TestDataReader.class.getResourceAsStream(path)) {
            if (file == null) {
                throw new IllegalStateException("Missing test data file " + path);
            }
            JavaType listOfType = JSON.getTypeFactory().constructCollectionType(List.class, type);
            List<T> items = JSON.readValue(file, listOfType);
            return items.stream();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
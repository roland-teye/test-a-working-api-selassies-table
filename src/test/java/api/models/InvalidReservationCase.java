package api.models;

import java.util.Map;

/** One row of testdata/invalid-reservations.json. */
public record InvalidReservationCase(
        String id, String scenario, Map<String, Object> change, int status, String field) {

    /** Used as the test's name in reports. */
    @Override
    public String toString() {
        return id + ": " + scenario;
    }
}
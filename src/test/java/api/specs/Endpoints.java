package api.specs;

public final class Endpoints {

    public static final String RESERVATIONS = "/api/v2/reservations";
    public static final String RESERVATION = "/api/v2/reservations/{id}";
    public static final String CANCELLATION = "/api/v2/reservations/{id}/cancellation";
    public static final String HISTORY = "/api/v2/reservations/{id}/history";
    public static final String AVAILABILITY = "/api/v2/availability";

    private Endpoints() {}
}
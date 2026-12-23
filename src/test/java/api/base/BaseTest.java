package api.base;

import api.utils.BookingDates;
import api.utils.Cleanup;
import io.restassured.RestAssured;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;

public abstract class BaseTest {

    protected LocalDate date;

    @BeforeAll
    static void logFailedRequests() {
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails();
    }

    @BeforeEach
    void chooseDate() {
        date = BookingDates.next();
    }

    @AfterEach
    void cancelReservations() {
        Cleanup.cancelReservationsOn(date);
    }
}
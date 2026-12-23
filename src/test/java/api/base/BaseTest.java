package api.base;

import api.utils.BookingDates;
import io.restassured.RestAssured;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;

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
}
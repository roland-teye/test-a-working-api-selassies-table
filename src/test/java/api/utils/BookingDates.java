package api.utils;

import java.time.LocalDate;
import java.util.Random;
import java.util.concurrent.atomic.AtomicLong;

/** Gives every test its own future date, so tests never compete for a table. */
public final class BookingDates {

    private static final LocalDate EARLIEST = LocalDate.of(2031, 1, 1);
    private static final AtomicLong NEXT_DAY = new AtomicLong(new Random().nextInt(1_000_000));

    private BookingDates() {}

    public static LocalDate next() {
        return EARLIEST.plusDays(NEXT_DAY.getAndIncrement());
    }
}
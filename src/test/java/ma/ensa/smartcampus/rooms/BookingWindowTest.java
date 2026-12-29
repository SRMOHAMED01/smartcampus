package ma.ensa.smartcampus.rooms;

import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;

class BookingWindowTest {
    private final BookingWindow window = new BookingWindow(LocalDateTime.of(2026, 12, 31, 10, 0));

    @Test void onlyFutureStartsAreAllowed() {
        assertFalse(window.allows(window.today().minusDays(1), 16));
        assertFalse(window.allows(window.today(), 10));
        assertTrue(window.allows(window.today(), 11));
    }

    @Test void supportsAdvanceBookingsAcrossMonthsWithin180Days() {
        assertTrue(window.allows(java.time.LocalDate.of(2027, 2, 15), 9));
        assertTrue(window.allows(java.time.LocalDate.of(2027, 3, 8), 14));
        assertTrue(window.allows(window.today().plusDays(179), 17));
        assertFalse(window.allows(window.today().plusDays(180), 8));
    }

    @Test void rejectsSaturdayAndSunday() {
        assertFalse(window.allows(window.today().plusDays(2), 12));
        assertFalse(window.allows(window.today().plusDays(3), 12));
    }

    @Test void checksBothMinuteBoundaries() {
        var day = window.today().plusDays(1);
        assertFalse(window.allows(day, java.time.LocalTime.of(7,59), java.time.LocalTime.of(9,0)));
        assertFalse(window.allows(day, java.time.LocalTime.of(17,0), java.time.LocalTime.of(18,1)));
        assertTrue(window.allows(day, java.time.LocalTime.of(8,0), java.time.LocalTime.of(18,0)));
    }

    @Test void respectsOpeningAndClosingTimes() {
        var tomorrow = window.today().plusDays(1);
        assertFalse(window.allows(tomorrow, 7));
        assertTrue(window.allows(tomorrow, 8));
        assertFalse(window.allows(tomorrow, 18));
    }
}

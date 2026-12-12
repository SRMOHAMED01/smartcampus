package ma.ensa.smartcampus.rooms;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

public record BookingWindow(LocalDateTime now) {
    public static final ZoneId CAMPUS = ZoneId.of("Africa/Casablanca");
    public static final int OPEN = 8, CLOSE = 18, DAYS = 7;

    public static BookingWindow current() {
        return new BookingWindow(LocalDateTime.now(Clock.system(CAMPUS)));
    }

    public LocalDate today() {
        return now.toLocalDate();
    }

    public boolean allows(LocalDate day, int hour) {
        return hour >= OPEN && hour < CLOSE && day.isBefore(today().plusDays(DAYS))
                && day.atTime(hour, 0).isAfter(now);
    }
}

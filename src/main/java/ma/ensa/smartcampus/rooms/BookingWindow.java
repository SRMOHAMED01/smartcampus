package ma.ensa.smartcampus.rooms;

import ma.ensa.smartcampus.util.CampusTime;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record BookingWindow(LocalDateTime now) {
    public static final int OPEN = 8, CLOSE = 18, DAYS = 7;

    public static BookingWindow current() {
        return new BookingWindow(CampusTime.now());
    }

    public LocalDate today() {
        return now.toLocalDate();
    }

    public boolean allows(LocalDate day, int hour) {
        return hour >= OPEN && hour < CLOSE && day.isBefore(today().plusDays(DAYS))
                && day.atTime(hour, 0).isAfter(now);
    }
}

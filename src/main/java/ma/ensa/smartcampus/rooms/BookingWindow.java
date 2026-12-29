package ma.ensa.smartcampus.rooms;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record BookingWindow(LocalDateTime now) {
    public static final int OPEN = 8, CLOSE = 18, DAYS = 180;

    public LocalDate today() {
        return now.toLocalDate();
    }

    public boolean allows(LocalDate day, int hour) {
        if (hour < OPEN || hour >= CLOSE) return false;
        return allows(day, java.time.LocalTime.of(hour,0), java.time.LocalTime.of(hour+1,0));
    }

    public boolean allows(LocalDate day, java.time.LocalTime start, java.time.LocalTime end) {
        return day != null && start != null && end != null && day.getDayOfWeek().getValue() <= 5
                && !start.isBefore(java.time.LocalTime.of(OPEN,0)) && !end.isAfter(java.time.LocalTime.of(CLOSE,0))
                && start.isBefore(end) && day.isBefore(today().plusDays(DAYS)) && day.atTime(start).isAfter(now);
    }
}

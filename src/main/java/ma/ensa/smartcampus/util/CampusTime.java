package ma.ensa.smartcampus.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

/** The campus calendar is independent of the host's time zone. */
public final class CampusTime {
    public static final ZoneId ZONE = ZoneId.of("Africa/Casablanca");

    private CampusTime() {}

    public static LocalDateTime now() {
        return LocalDateTime.now(ZONE);
    }

    public static LocalDate today() {
        return LocalDate.now(ZONE);
    }
}

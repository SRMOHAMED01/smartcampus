package ma.ensa.smartcampus.dto;

import ma.ensa.smartcampus.model.Role;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record RoomCalendar(String name, Role role, LocalDateTime now, int days, int open, int close,
                           Schedule schedule) {
    public record Schedule(List<RoomInfo> rooms, List<Slot> slots) {}
    public record RoomInfo(int id, String name, String location, int capacity, String equipment) {}
    public record Slot(int room, LocalDate day, int hour, Integer bookingId) {}
}

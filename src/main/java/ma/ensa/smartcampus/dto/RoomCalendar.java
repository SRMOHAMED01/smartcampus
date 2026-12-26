package ma.ensa.smartcampus.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import ma.ensa.smartcampus.model.RoleEnum;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data @NoArgsConstructor @AllArgsConstructor
public class RoomCalendar {
    private String name;
    private RoleEnum role;
    private LocalDateTime now;
    private int days;
    private int open;
    private int close;
    private Schedule schedule;

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class Schedule {
        private List<RoomInfo> rooms;
        private List<Slot> slots;
    }
    @Data @NoArgsConstructor @AllArgsConstructor
    public static class RoomInfo {
        private int id; private String name; private String location;
        private int capacity; private String equipment; private java.util.Map<Integer,Integer> quantities;
    }
    @Data @NoArgsConstructor @AllArgsConstructor
    public static class Slot {
        private int room; private LocalDate day; private int hour; private Integer bookingId; private String status; private java.time.LocalTime start; private java.time.LocalTime end;
    }
}

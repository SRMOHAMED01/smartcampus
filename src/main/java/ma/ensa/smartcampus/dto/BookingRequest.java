package ma.ensa.smartcampus.dto;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BookingRequest {
    @Positive
    private int room;
    @NotNull
    private LocalDate day;
    @Min(8) @Max(17)
    private Integer hour;
    private java.time.LocalTime start;
    private java.time.LocalTime end;

    private java.util.Map<Integer,Integer> equipment = new java.util.LinkedHashMap<>();
    @Positive
    private int groupSize = 1;
    @Size(max = 300)
    private String purpose;

    public int room() { return room; }
    public LocalDate day() { return day; }
    public java.time.LocalTime start() { return start != null ? start : hour == null ? null : java.time.LocalTime.of(hour,0); }
    public java.time.LocalTime end() { return end != null ? end : start == null && hour != null ? start().plusHours(1) : null; }
}

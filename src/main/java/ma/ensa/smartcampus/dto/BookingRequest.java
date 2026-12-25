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
    private int hour;

    public int room() { return room; }
    public LocalDate day() { return day; }
    public int hour() { return hour; }
}

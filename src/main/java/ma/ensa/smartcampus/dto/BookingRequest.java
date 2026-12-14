package ma.ensa.smartcampus.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record BookingRequest(@Positive int room, @NotNull LocalDate day, @Min(8) @Max(17) int hour) {}

package ma.ensa.smartcampus.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AttendanceRequest {
    @NotNull
    private Integer session;
    @NotNull
    private Integer student;
    @NotNull
    private LocalDate date;
    @NotBlank
    @Pattern(regexp = "Présent|Absent|Justifié")
    private String status;

    public Integer session() { return session; }
    public Integer student() { return student; }
    public LocalDate date() { return date; }
    public String status() { return status; }
}

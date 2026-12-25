package ma.ensa.smartcampus.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;

import java.time.LocalDate;

@Entity
@Table(name = "calendar_blocked_days")
@Getter
public class BlockedDay {
    @Id
    private LocalDate day;
    private String reason;
}

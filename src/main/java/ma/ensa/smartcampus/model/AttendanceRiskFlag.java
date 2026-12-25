package ma.ensa.smartcampus.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "attendance_risk_flags")
@Getter
@NoArgsConstructor
public class AttendanceRiskFlag {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private int studentId;
    private int courseId;
    private LocalDateTime createdAt;

    public AttendanceRiskFlag(int studentId, int courseId) {
        this.studentId = studentId;
        this.courseId = courseId;
        this.createdAt = LocalDateTime.now();
    }
}

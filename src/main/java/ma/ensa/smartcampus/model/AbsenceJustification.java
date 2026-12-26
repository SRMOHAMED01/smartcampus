package ma.ensa.smartcampus.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "absence_justifications")
@Getter
@NoArgsConstructor
public class AbsenceJustification {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private int studentId;
    private int sessionId;
    private LocalDate heldOn;
    private String reason;
    private String fileName;
    private String contentType;
    @Lob
    private byte[] content;
    @lombok.Setter
    private String status;
    private LocalDateTime submittedAt;

    public AbsenceJustification(int studentId, int sessionId, LocalDate heldOn, String reason,
                                String fileName, String contentType, byte[] content) {
        this.studentId = studentId;
        this.sessionId = sessionId;
        this.heldOn = heldOn;
        this.reason = reason;
        this.fileName = fileName;
        this.contentType = contentType;
        this.content = content;
        this.status = "PENDING";
        this.submittedAt = LocalDateTime.now();
    }
}

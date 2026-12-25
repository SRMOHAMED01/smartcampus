package ma.ensa.smartcampus.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "audit_log")
@Getter
@NoArgsConstructor
public class AuditLog {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Integer actorId;
    @Column(nullable = false)
    private String action;
    @Column(nullable = false)
    private String entityType;
    private String entityId;
    private String details;
    @Column(nullable = false)
    private LocalDateTime createdAt;

    public AuditLog(Integer actorId, String action, String entityType, String entityId, String details) {
        this.actorId = actorId;
        this.action = action;
        this.entityType = entityType;
        this.entityId = entityId;
        this.details = details;
        this.createdAt = LocalDateTime.now();
    }
}

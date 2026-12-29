package ma.ensa.smartcampus.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;

@Entity
@Table(name = "room_bookings")
@Getter
@Setter
public class Booking {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    private int roomId;
    private int userId;
    private LocalDate day;
    private int startHour;
    private int endHour;
    private java.time.LocalTime startTime;
    private java.time.LocalTime endTime;
    private int groupSize = 1;
    @Enumerated(EnumType.STRING)
    private BookingStatus status = BookingStatus.PENDING;
    private String rejectionReason;
    @Column(length = 300)
    private String purpose;

    protected Booking() {}

    public Booking(int roomId, int userId, LocalDate day, int startHour) {
        this.roomId = roomId;
        this.userId = userId;
        this.day = day;
        this.startHour = startHour;
        this.endHour = startHour + 1;
        this.startTime = java.time.LocalTime.of(startHour,0);
        this.endTime = startTime.plusHours(1);
    }

    public void approve() {
        status = BookingStatus.APPROVED;
        rejectionReason = null;
    }

    public void reject(String reason) {
        status = BookingStatus.REJECTED;
        rejectionReason = reason;
    }

    public void expire() {
        status = BookingStatus.EXPIRED;
    }
}

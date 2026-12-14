package ma.ensa.smartcampus.model;

import jakarta.persistence.*;
import lombok.Getter;
import java.time.LocalDate;

@Entity
@Table(name = "room_bookings", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"room_id", "day", "start_hour"}),
        @UniqueConstraint(columnNames = {"user_id", "day", "start_hour"})})
@Getter
public class Booking {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    private int roomId;
    private int userId;
    private LocalDate day;
    private int startHour;

    protected Booking() {}

    public Booking(int roomId, int userId, LocalDate day, int startHour) {
        this.roomId = roomId;
        this.userId = userId;
        this.day = day;
        this.startHour = startHour;
    }
}

package ma.ensa.smartcampus.repositories;

import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import ma.ensa.smartcampus.dto.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class RoomScheduleRepository {
    private final JdbcTemplate db;

    public List<BookingHistoryResponse> history(int userId) {
        return db.query("""
                select b.id as "bookingId",b.room_id as room,r.name,b.day,b.start_time as start,b.end_time as "end",
                       b.status,b.rejection_reason as reason,b.purpose from room_bookings b join study_rooms r on r.id=b.room_id
                where b.user_id=? order by b.day desc,b.start_time desc,b.id desc
                """, (rs,row) -> new BookingHistoryResponse(rs.getInt(1), rs.getInt(2),
                        rs.getString(3), rs.getObject(4,LocalDate.class), rs.getObject(5,LocalTime.class),
                        rs.getObject(6,LocalTime.class), rs.getString(7), rs.getString(8), rs.getString(9)), userId);
    }

    public record Lesson(int room, String day, LocalTime start, LocalTime end) {}

    public List<Lesson> lessons() {
        return db.query("""
                select r.id,t.jour,t.heure_debut,t.heure_fin from emploi_du_temps t join study_rooms r on r.name=t.salle
                """, (rs,row) -> new Lesson(rs.getInt(1), rs.getString(2),
                        rs.getObject(3,LocalTime.class), rs.getObject(4,LocalTime.class)));
    }

    public List<RoomCalendar.Slot> exams(LocalDate first, LocalDate last) {
        return db.query("""
                select r.id, e.date_examen, e.heure_debut, e.heure_fin from examens e
                join study_rooms r on r.name=e.salle where e.date_examen between ? and ?
                """, (rs,row) -> new RoomCalendar.Slot(rs.getInt(1),rs.getDate(2).toLocalDate(),
                        rs.getTime(3).toLocalTime().getHour(), null,"APPROVED",rs.getTime(3).toLocalTime(),
                        rs.getTime(4).toLocalTime()), first,last);
    }
}

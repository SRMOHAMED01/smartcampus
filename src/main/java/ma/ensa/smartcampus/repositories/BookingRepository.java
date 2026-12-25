package ma.ensa.smartcampus.repositories;

import ma.ensa.smartcampus.model.Booking;
import ma.ensa.smartcampus.model.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import java.time.LocalDate;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Integer> {
    List<Booking> findByDayBetweenOrderByDayAscStartHourAsc(LocalDate first, LocalDate last);
    List<Booking> findByStatusOrderByDayAscStartHourAsc(BookingStatus status);

    @Query(value = """
            select count(*) from room_bookings b
            where b.room_id = :roomId
              and b.day = :day
              and b.status = 'APPROVED'
              and :startHour < b.end_hour
              and b.start_hour < :endHour
            """, nativeQuery = true)
    long approvedConflicts(int roomId, LocalDate day, int startHour, int endHour);

    @Query(value = """
            select count(*) from emploi_du_temps t
            where t.salle = (select r.name from study_rooms r where r.id = :roomId)
              and t.jour = :day
              and :startHour < extract(hour from t.heure_fin)
              and extract(hour from t.heure_debut) < :endHour
            """, nativeQuery = true)
    long timetableConflicts(int roomId, String day, int startHour, int endHour);

    @Query(value = """
            select count(*) from examens e
            where e.salle = (select r.name from study_rooms r where r.id = :roomId)
              and e.date_examen = :day
              and :startHour < extract(hour from e.heure_fin)
              and extract(hour from e.heure_debut) < :endHour
            """, nativeQuery = true)
    long examConflicts(int roomId, LocalDate day, int startHour, int endHour);

    @Modifying
    @Query("""
            delete from Booking b where b.id = :id and b.userId = :owner
              and (b.day > :today or (b.day = :today and b.startHour > :hour))
            """)
    int cancel(int id, int owner, LocalDate today, int hour);
}

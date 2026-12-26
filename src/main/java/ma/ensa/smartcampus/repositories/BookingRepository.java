package ma.ensa.smartcampus.repositories;

import ma.ensa.smartcampus.model.Booking;
import ma.ensa.smartcampus.model.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Integer> {
    List<Booking> findByDayBetweenOrderByDayAscStartHourAsc(LocalDate first, LocalDate last);
    List<Booking> findByStatusOrderByDayAscStartHourAsc(BookingStatus status);

    @Query(value = """
            select count(*) from room_bookings b
            where (b.room_id = :roomId or b.user_id = :userId)
              and b.day = :day
              and b.status = 'APPROVED'
              and :start < b.end_time
              and b.start_time < :end
            """, nativeQuery = true)
    long approvedConflicts(int roomId, int userId, LocalDate day, LocalTime start, LocalTime end);

    @Query(value = """
            select count(*) from room_bookings
            where user_id = :userId and day = :day and status = 'PENDING'
              and :start < end_time and start_time < :end
            """, nativeQuery = true)
    long pendingUserConflicts(int userId, LocalDate day, LocalTime start, LocalTime end);

    @Query(value = """
            select count(*) from emploi_du_temps t
            where t.salle = (select r.name from study_rooms r where r.id = :roomId)
              and t.jour = :day
              and :start < t.heure_fin
              and t.heure_debut < :end
            """, nativeQuery = true)
    long timetableConflicts(int roomId, String day, java.time.LocalTime start, java.time.LocalTime end);

    @Query(value = """
            select count(*) from examens e
            where e.salle = (select r.name from study_rooms r where r.id = :roomId)
              and e.date_examen = :day
              and :start < e.heure_fin
              and e.heure_debut < :end
            """, nativeQuery = true)
    long examConflicts(int roomId, LocalDate day, java.time.LocalTime start, java.time.LocalTime end);

    @Modifying
    @Query("update Booking b set b.status = ma.ensa.smartcampus.model.BookingStatus.EXPIRED where b.id = :id and b.status = ma.ensa.smartcampus.model.BookingStatus.PENDING")
    int expireIfPending(int id);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.id = :id")
    java.util.Optional<Booking> findLockedById(int id);

    @Modifying
    @Query("""
            update Booking b set b.status = ma.ensa.smartcampus.model.BookingStatus.CANCELLED where b.id = :id and b.userId = :owner
              and b.status in (ma.ensa.smartcampus.model.BookingStatus.PENDING, ma.ensa.smartcampus.model.BookingStatus.APPROVED)
              and (b.day > :today or (b.day = :today and b.startTime > :time))
            """)
    int cancel(int id, int owner, LocalDate today, java.time.LocalTime time);
}

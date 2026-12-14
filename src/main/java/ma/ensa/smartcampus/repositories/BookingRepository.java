package ma.ensa.smartcampus.repositories;

import ma.ensa.smartcampus.model.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import java.time.LocalDate;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Integer> {
    List<Booking> findByDayBetweenOrderByDayAscStartHourAsc(LocalDate first, LocalDate last);

    @Modifying
    @Query("""
            delete from Booking b where b.id = :id and b.userId = :owner
              and (b.day > :today or (b.day = :today and b.startHour > :hour))
            """)
    int cancel(int id, int owner, LocalDate today, int hour);
}

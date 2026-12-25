package ma.ensa.smartcampus.repositories;

import ma.ensa.smartcampus.model.BlockedDay;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;

public interface BlockedDayRepository extends JpaRepository<BlockedDay, LocalDate> {
}

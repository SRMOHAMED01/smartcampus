package ma.ensa.smartcampus.repositories;

import ma.ensa.smartcampus.model.AcademicYear;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AcademicAdminRepository extends JpaRepository<AcademicYear,Integer> {}

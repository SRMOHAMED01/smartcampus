package ma.ensa.smartcampus.repositories;

import ma.ensa.smartcampus.model.Semester;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SemesterRepository extends JpaRepository<Semester,Integer> {}

package ma.ensa.smartcampus.repositories;

import ma.ensa.smartcampus.model.Program;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProgramRepository extends JpaRepository<Program,Integer> {}

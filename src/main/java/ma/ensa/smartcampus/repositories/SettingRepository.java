package ma.ensa.smartcampus.repositories;

import ma.ensa.smartcampus.model.Setting;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SettingRepository extends JpaRepository<Setting, String> {
}

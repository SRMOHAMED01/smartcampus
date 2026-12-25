package ma.ensa.smartcampus.services;

import ma.ensa.smartcampus.security.CampusPrincipal;
import ma.ensa.smartcampus.dto.Message;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;

public interface AbsenceJustificationService {
    Message submit(CampusPrincipal user, int session, LocalDate heldOn, String reason, MultipartFile file);
}

package ma.ensa.smartcampus.services;

import ma.ensa.smartcampus.security.CampusPrincipal;
import ma.ensa.smartcampus.dto.Message;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;

public interface AbsenceJustificationService {
    record Summary(long id, int session, int student, LocalDate heldOn, String reason, String status, String fileName) {}
    java.util.List<Summary> list(CampusPrincipal user);
    Message decide(CampusPrincipal user, long id, boolean accept);
    org.springframework.http.ResponseEntity<byte[]> attachment(CampusPrincipal user, long id);

    Message submit(CampusPrincipal user, int session, LocalDate heldOn, String reason, MultipartFile file);
}

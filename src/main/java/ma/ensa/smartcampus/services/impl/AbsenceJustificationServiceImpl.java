package ma.ensa.smartcampus.services.impl;

import lombok.RequiredArgsConstructor;
import ma.ensa.smartcampus.dto.Message;
import ma.ensa.smartcampus.exception.ApiException;
import ma.ensa.smartcampus.model.AbsenceJustification;
import ma.ensa.smartcampus.repositories.AbsenceJustificationRepository;
import ma.ensa.smartcampus.repositories.AcademicRepository;
import ma.ensa.smartcampus.repositories.SettingRepository;
import ma.ensa.smartcampus.security.CampusPrincipal;
import ma.ensa.smartcampus.services.AbsenceJustificationService;
import ma.ensa.smartcampus.services.NotificationService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AbsenceJustificationServiceImpl implements AbsenceJustificationService {
    private final AbsenceJustificationRepository justifications;
    private final AcademicRepository academic;
    private final SettingRepository settings;
    private final NotificationService notifications;
    private final Clock clock;

    @Override
    @Transactional
    public Message submit(CampusPrincipal user, int session, LocalDate heldOn,
                                      String reason, MultipartFile file) {
        if (file == null || file.isEmpty()) throw ApiException.invalid("Fichier requis.");
        int maxBytes = settingInt("justification_max_bytes", 5242880);
        if (file.getSize() > maxBytes) throw ApiException.invalid("Fichier trop volumineux.");
        String type = file.getContentType();
        if (!Map.of("application/pdf", "PDF", "image/jpeg", "JPG", "image/png", "PNG").containsKey(type)) {
            throw ApiException.invalid("Format de fichier non autorisé.");
        }
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Fichier illisible.");
        }
        if (!validSignature(type, bytes)) throw ApiException.invalid("Contenu du fichier invalide.");
        if (justifications.existsByStudentIdAndSessionIdAndHeldOn(user.getId(), session, heldOn)) {
            throw new ApiException(HttpStatus.CONFLICT, "Une justification existe déjà.");
        }
        int deadlineDays = settingInt("justification_deadline_days", 5);
        if (heldOn.plusDays(deadlineDays).isBefore(LocalDate.now(clock))) {
            throw ApiException.invalid("Délai de justification dépassé.");
        }
        if (academic.attendanceStatus(user.getId(), session, heldOn) != 1) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Absence introuvable.");
        }
        justifications.save(new AbsenceJustification(user.getId(), session, heldOn, reason,
                file.getOriginalFilename(), type, bytes));
        notifications.notify(null, ma.ensa.smartcampus.model.RoleEnum.ADMINISTRATEUR,
                "JUSTIFICATION_SUBMITTED", "Justification d’absence",
                "Une justification a été soumise.", "/absences");
        return new Message("Justification envoyée.");
    }

    @Override
    @Transactional(readOnly = true)
    public java.util.List<Summary> list(CampusPrincipal user) {
        var rows = switch (user.getRole()) {
            case ADMINISTRATEUR -> justifications.findAll();
            case PROFESSEUR -> justifications.forTeacher(user.getId());
            case ETUDIANT -> justifications.findByStudentIdOrderBySubmittedAtDesc(user.getId());
        };
        return rows.stream().map(j -> new Summary(j.getId(), j.getSessionId(), j.getStudentId(),
                j.getHeldOn(), j.getReason(), j.getStatus(), j.getFileName())).toList();
    }

    private void authorize(CampusPrincipal user, AbsenceJustification j) {
        boolean allowed = switch (user.getRole()) {
            case ADMINISTRATEUR -> true;
            case ETUDIANT -> j.getStudentId() == user.getId();
            case PROFESSEUR -> academic.attendanceOwnershipCount(j.getSessionId(), user.getId(), j.getStudentId()) > 0;
        };
        if (!allowed) throw new ApiException(HttpStatus.FORBIDDEN, "Accès refusé.");
    }

    @Override
    @Transactional(readOnly = true)
    public org.springframework.http.ResponseEntity<byte[]> attachment(CampusPrincipal user, long id) {
        var j = justifications.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Justificatif introuvable."));
        authorize(user, j);
        return org.springframework.http.ResponseEntity.ok().header("Content-Disposition", "attachment")
                .contentType(org.springframework.http.MediaType.parseMediaType(j.getContentType())).body(j.getContent());
    }

    @Override
    @Transactional
    public Message decide(CampusPrincipal user, long id, boolean accept) {
        var j = justifications.findLocked(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Justificatif introuvable."));
        authorize(user, j);
        if (!"PENDING".equals(j.getStatus())) throw new ApiException(HttpStatus.CONFLICT, "Demande déjà traitée.");
        if (accept) academic.saveAttendance(j.getSessionId(), j.getStudentId(), j.getHeldOn(), "Justifié");
        j.setStatus(accept ? "APPROVED" : "REJECTED");
        notifications.notify(j.getStudentId(), null, "JUSTIFICATION_DECIDED", "Justificatif traité",
                accept ? "Votre justificatif a été accepté." : "Votre justificatif a été refusé.", "/absences");
        return new Message("Décision enregistrée.");
    }

    private boolean validSignature(String type, byte[] bytes) {
        if ("application/pdf".equals(type)) return bytes.length > 4 &&
                bytes[0]=='%' && bytes[1]=='P' && bytes[2]=='D' && bytes[3]=='F';
        if ("image/jpeg".equals(type)) return bytes.length > 3 &&
                (bytes[0]&255)==255 && (bytes[1]&255)==216 && (bytes[2]&255)==255;
        return bytes.length > 8 &&
                (bytes[0]&255)==137 && bytes[1]==80 && bytes[2]==78 && bytes[3]==71;
    }

    private int settingInt(String key, int defaultValue) {
        try {
            return Integer.parseInt(settings.findById(key).map(v -> v.getValue()).orElse(String.valueOf(defaultValue)));
        } catch (RuntimeException ex) {
            return defaultValue;
        }
    }
}

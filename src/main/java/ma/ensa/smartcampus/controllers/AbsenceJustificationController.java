package ma.ensa.smartcampus.controllers;

import lombok.RequiredArgsConstructor;
import ma.ensa.smartcampus.dto.Message;
import ma.ensa.smartcampus.security.CampusPrincipal;
import ma.ensa.smartcampus.services.AbsenceJustificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/absences")
@RequiredArgsConstructor
public class AbsenceJustificationController {
    private final AbsenceJustificationService service;

    @GetMapping("/justifications")
    public java.util.List<AbsenceJustificationService.Summary> list(@AuthenticationPrincipal CampusPrincipal user) {
        return service.list(user);
    }

    @GetMapping("/justifications/{id}/file")
    public ResponseEntity<byte[]> attachment(@AuthenticationPrincipal CampusPrincipal user, @PathVariable long id) {
        return service.attachment(user, id);
    }

    @PostMapping("/justifications/{id}/decision")
    @PreAuthorize("hasAnyRole('PROFESSEUR','ADMINISTRATEUR')")
    public Message decide(@AuthenticationPrincipal CampusPrincipal user, @PathVariable long id, @RequestParam boolean accept) {
        return service.decide(user, id, accept);
    }

    @PostMapping("/justifications")
    @PreAuthorize("hasRole('ETUDIANT')")
    public ResponseEntity<Message> submit(
            @AuthenticationPrincipal CampusPrincipal user,
            @RequestParam int session,
            @RequestParam LocalDate heldOn,
            @RequestParam(required = false) String reason,
            @RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(service.submit(user, session, heldOn, reason, file));
    }
}

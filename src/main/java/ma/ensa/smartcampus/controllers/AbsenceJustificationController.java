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

package ma.ensa.smartcampus.controllers;

import lombok.RequiredArgsConstructor;
import ma.ensa.smartcampus.dto.Message;
import ma.ensa.smartcampus.dto.PasswordChangeRequest;
import ma.ensa.smartcampus.security.CampusPrincipal;
import ma.ensa.smartcampus.services.AccountService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;


@RestController
@RequestMapping("/api/v1/account")
@RequiredArgsConstructor
public class AccountController {
    private final AccountService accountService;

    @PutMapping("/password")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Message> changePassword(
            @AuthenticationPrincipal CampusPrincipal user,
            @Valid @RequestBody PasswordChangeRequest request) {
        return ResponseEntity.ok(accountService.changePassword(user, request.currentPassword(),
                request.newPassword()));
    }
}

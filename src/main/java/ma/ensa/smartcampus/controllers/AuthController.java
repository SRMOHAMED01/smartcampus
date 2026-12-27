package ma.ensa.smartcampus.controllers;

import org.springframework.http.ResponseEntity;
import lombok.RequiredArgsConstructor;
import ma.ensa.smartcampus.dto.Profile;
import ma.ensa.smartcampus.security.CampusPrincipal;
import ma.ensa.smartcampus.services.AuthService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService auth;

    @GetMapping("/session/bootstrap")
    public ResponseEntity<Profile> bootstrap(@AuthenticationPrincipal CampusPrincipal user) {
        return user == null ? ResponseEntity.noContent().build() : ResponseEntity.ok(auth.profile(user));
    }

    public record SessionState(boolean authenticated,
                               @com.fasterxml.jackson.annotation.JsonUnwrapped Profile profile) {}

    @GetMapping("/session")
    public SessionState session(@AuthenticationPrincipal CampusPrincipal user) {
        return user == null ? new SessionState(false, null) : new SessionState(true, auth.profile(user));
    }

    @GetMapping("/csrf")
    public CsrfToken csrf(CsrfToken token) {
        return token;
    }
}

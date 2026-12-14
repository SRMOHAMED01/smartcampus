package ma.ensa.smartcampus.controllers;

import lombok.RequiredArgsConstructor;
import ma.ensa.smartcampus.dto.*;
import ma.ensa.smartcampus.security.CampusPrincipal;
import ma.ensa.smartcampus.services.DashboardService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class DashboardController {
    private final DashboardService service;

    @GetMapping("/dashboard")
    public Dashboard dashboard(@AuthenticationPrincipal CampusPrincipal user) {
        return service.load(user);
    }
}

package ma.ensa.smartcampus.controllers;

import lombok.RequiredArgsConstructor;
import ma.ensa.smartcampus.dto.*;
import ma.ensa.smartcampus.security.CampusPrincipal;
import ma.ensa.smartcampus.services.RoomService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class RoomController {
    private final RoomService service;

    @GetMapping("/rooms")
    public RoomCalendar list(@AuthenticationPrincipal CampusPrincipal user) {
        return service.calendar(user);
    }

    @PostMapping("/bookings")
    @ResponseStatus(HttpStatus.CREATED)
    public Message reserve(@AuthenticationPrincipal CampusPrincipal user,
                           @Valid @RequestBody BookingRequest request) {
        service.reserve(user.getId(), request);
        return new Message("Réservation confirmée.");
    }

    @DeleteMapping("/bookings/{id}")
    public Message cancel(@AuthenticationPrincipal CampusPrincipal user, @PathVariable int id) {
        service.cancel(user.getId(), id);
        return new Message("Réservation annulée.");
    }
}

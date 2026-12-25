package ma.ensa.smartcampus.controllers;

import lombok.RequiredArgsConstructor;
import jakarta.validation.Valid;
import ma.ensa.smartcampus.dto.BookingDecisionRequest;
import ma.ensa.smartcampus.dto.Message;
import ma.ensa.smartcampus.dto.RoomBookingAdminResponse;
import ma.ensa.smartcampus.services.RoomAdminService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/room-bookings")
@RequiredArgsConstructor
public class RoomAdminController {
    private final RoomAdminService roomAdminService;

    @GetMapping
    public List<RoomBookingAdminResponse> bookings(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer roomId) {
        return roomAdminService.bookings(status, roomId);
    }

    @PostMapping("/{bookingId}/approve")
    public Message approve(@PathVariable int bookingId) {
        roomAdminService.approve(bookingId);
        return new Message("Réservation approuvée.");
    }

    @PostMapping("/{bookingId}/reject")
    public Message reject(@PathVariable int bookingId,
                          @Valid @RequestBody(required = false) BookingDecisionRequest request) {
        roomAdminService.reject(bookingId, request == null ? null : request.getReason());
        return new Message("Réservation rejetée.");
    }

    @PostMapping("/expire-pending")
    public Message expirePending() {
        roomAdminService.expirePending();
        return new Message("Réservations expirées mises à jour.");
    }
}

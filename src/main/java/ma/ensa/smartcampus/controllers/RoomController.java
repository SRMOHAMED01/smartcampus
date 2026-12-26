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

    private final ma.ensa.smartcampus.services.EquipmentService equipment;

    @GetMapping("/equipment")
    public java.util.List<java.util.Map<String,Object>> equipment() { return equipment.types(); }

    @GetMapping("/admin/rooms/{id}/equipment")
    public java.util.Map<Integer,Integer> inventory(@PathVariable int id) { return equipment.room(id); }

    @PutMapping("/admin/rooms/{id}/equipment")
    public Message assign(@PathVariable int id, @RequestBody java.util.Map<Integer,Integer> quantities) {
        equipment.assign(id, quantities);
        return new Message("Équipement enregistré.");
    }

    private final org.springframework.jdbc.core.JdbcTemplate db;

    @GetMapping("/bookings/mine")
    public java.util.List<java.util.Map<String,Object>> mine(@AuthenticationPrincipal CampusPrincipal user) {
        return db.queryForList("""
                select b.id as "bookingId",b.room_id as room,r.name,b.day,b.start_time as start,b.end_time as "end",
                       b.status,b.rejection_reason as reason from room_bookings b join study_rooms r on r.id=b.room_id
                where b.user_id=? order by b.day desc,b.start_time desc,b.id desc
                """, user.getId());
    }

    @GetMapping("/rooms")
    public RoomCalendar list(@AuthenticationPrincipal CampusPrincipal user) {
        return service.calendar(user);
    }

    @PostMapping("/bookings")
    @ResponseStatus(HttpStatus.CREATED)
    public Message reserve(@AuthenticationPrincipal CampusPrincipal user,
                           @Valid @RequestBody BookingRequest request) {
        service.reserve(user.getId(), request);
        return new Message("Demande transmise pour approbation.");
    }

    @DeleteMapping("/bookings/{id}")
    public Message cancel(@AuthenticationPrincipal CampusPrincipal user, @PathVariable int id) {
        service.cancel(user.getId(), id);
        return new Message("Réservation annulée.");
    }
}

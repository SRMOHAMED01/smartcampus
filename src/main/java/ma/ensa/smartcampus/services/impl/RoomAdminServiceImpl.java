package ma.ensa.smartcampus.services.impl;

import lombok.RequiredArgsConstructor;
import ma.ensa.smartcampus.dto.RoomBookingAdminResponse;
import ma.ensa.smartcampus.exception.ApiException;
import ma.ensa.smartcampus.model.*;
import ma.ensa.smartcampus.repositories.*;
import ma.ensa.smartcampus.services.NotificationService;
import ma.ensa.smartcampus.services.RoomAdminService;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class RoomAdminServiceImpl implements RoomAdminService {
    private final BookingRepository bookings;
    private final RoomRepository rooms;
    private final UserRepository users;
    private final NotificationService notifications;
    private final Clock clock;
    private final ma.ensa.smartcampus.services.EquipmentService equipment;

    @Override
    @Transactional(readOnly = true)
    public List<RoomBookingAdminResponse> bookings(String status, Integer roomId) {
        List<Booking> source;
        if (status == null || status.isBlank()) {
            source = bookings.findAll();
        } else {
            try {
                source = bookings.findByStatusOrderByDayAscStartHourAsc(BookingStatus.valueOf(status.toUpperCase()));
            } catch (IllegalArgumentException ex) {
                throw ApiException.invalid("Statut de réservation invalide.");
            }
        }
        if (roomId != null) source = source.stream().filter(booking -> booking.getRoomId() == roomId).toList();
        List<RoomBookingAdminResponse> result = new ArrayList<>();
        for (Booking booking : source) {
            result.add(new RoomBookingAdminResponse(
                    booking.getId(), booking.getRoomId(),
                    rooms.findById(booking.getRoomId()).map(Room::getName).orElse(null),
                    booking.getUserId(),
                    users.findById(booking.getUserId()).map(User::fullName).orElse(null),
                    booking.getDay(), booking.getStartHour(), booking.getEndHour(),
                    booking.getStartTime(), booking.getEndTime(), booking.getGroupSize(), booking.getStatus(), booking.getRejectionReason(), booking.getPurpose(), equipment.booking(booking.getId())));
        }
        return result;
    }

    @Override
    @Transactional
    public void approve(int bookingId) {
        Booking booking = bookings.findLockedById(bookingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Réservation introuvable."));
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new ApiException(HttpStatus.CONFLICT, "Cette réservation n'est plus en attente.");
        }
        Room room = rooms.findLockedById(booking.getRoomId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Salle introuvable."));
        users.findLockedById(booking.getUserId()).orElseThrow(() -> ApiException.invalid("Utilisateur introuvable."));
        var window = new ma.ensa.smartcampus.rooms.BookingWindow(LocalDateTime.now(clock));
        if (!room.isBookable() || !window.allows(booking.getDay(), booking.getStartTime(), booking.getEndTime())
                || groupExceedsCapacity(room, booking) || hasConflict(room, booking)) {
            throw new ApiException(HttpStatus.CONFLICT, "Conflit détecté lors de l'approbation.");
        }
        equipment.validate(room.getId(), equipment.booking(bookingId));
        booking.approve();
        bookings.save(booking);
        notifications.notify(booking.getUserId(), null, "BOOKING_APPROVED",
                "Réservation approuvée", "Votre demande de salle a été approuvée.", "/reservations");
    }

    @Override
    @Transactional
    public void reject(int bookingId, String reason) {
        if (reason == null || reason.isBlank()) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Un motif de rejet est requis.");
        }
        Booking booking = bookings.findLockedById(bookingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Réservation introuvable."));
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new ApiException(HttpStatus.CONFLICT, "Cette réservation n'est plus en attente.");
        }
        booking.reject(reason.strip());
        bookings.save(booking);
        notifications.notify(booking.getUserId(), null, "BOOKING_REJECTED",
                "Réservation rejetée", "Votre demande de salle a été rejetée.", "/reservations");
    }

    @Override
    @Transactional
    @Scheduled(fixedRate = 300000)
    public void expirePending() {
        LocalDateTime now = LocalDateTime.now(clock);
        for (Booking booking : bookings.findByStatusOrderByDayAscStartHourAsc(BookingStatus.PENDING)) {
            if (booking.getDay().atTime(booking.getStartTime()).isBefore(now)) {
                bookings.expireIfPending(booking.getId());
            }
        }
    }

    private boolean groupExceedsCapacity(Room room, Booking booking) {
        return booking.getGroupSize() > room.getCapacity();
    }

    private boolean hasConflict(Room room, Booking booking) {
        if (bookings.approvedConflicts(room.getId(), booking.getUserId(), booking.getDay(),
                booking.getStartTime(), booking.getEndTime()) > 0) return true;
        if (bookings.timetableConflicts(room.getId(), frenchDay(booking.getDay()),
                booking.getStartTime(), booking.getEndTime()) > 0) return true;
        return bookings.examConflicts(room.getId(), booking.getDay(),
                booking.getStartTime(), booking.getEndTime()) > 0;
    }

    static String frenchDay(java.time.LocalDate day) {
        return switch (day.getDayOfWeek()) {
            case MONDAY -> "LUNDI";
            case TUESDAY -> "MARDI";
            case WEDNESDAY -> "MERCREDI";
            case THURSDAY -> "JEUDI";
            case FRIDAY -> "VENDREDI";
            default -> "";
        };
    }
}

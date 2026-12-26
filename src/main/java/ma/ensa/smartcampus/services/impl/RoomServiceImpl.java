package ma.ensa.smartcampus.services.impl;

import lombok.RequiredArgsConstructor;
import ma.ensa.smartcampus.dto.*;
import ma.ensa.smartcampus.model.*;
import ma.ensa.smartcampus.repositories.*;
import ma.ensa.smartcampus.security.CampusPrincipal;
import ma.ensa.smartcampus.services.RoomService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ma.ensa.smartcampus.dto.RoomCalendar.*;
import ma.ensa.smartcampus.exception.ApiException;
import ma.ensa.smartcampus.rooms.BookingWindow;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import java.time.Clock;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RoomServiceImpl implements RoomService {
    private final RoomRepository rooms;
    private final BookingRepository bookings;
    private final UserRepository users;
    private final Clock clock;
    private final org.springframework.jdbc.core.JdbcTemplate db;
    private final ma.ensa.smartcampus.services.EquipmentService equipment;
    private final ma.ensa.smartcampus.services.NotificationService notifications;

    @Override
    public RoomCalendar calendar(CampusPrincipal user) {
        var window = new BookingWindow(LocalDateTime.now(clock));
        var catalog = rooms.findAll(Sort.by("id")).stream().filter(Room::isBookable)
                .map(r -> new RoomInfo(r.getId(), r.getName(), r.getLocation(), r.getCapacity(), r.getEquipment(), equipment.room(r.getId())))
                .toList();
        var slots = new java.util.ArrayList<Slot>();
        var first = window.today();
        var last = first.plusDays(BookingWindow.DAYS - 1);
        for (var b : bookings.findByDayBetweenOrderByDayAscStartHourAsc(first,last)) {
            if (b.getStatus() == BookingStatus.APPROVED || b.getUserId() == user.getId())
                slots.add(new Slot(b.getRoomId(),b.getDay(),b.getStartHour(),b.getUserId() == user.getId() ? b.getId() : null,
                        b.getStatus().name(), b.getStartTime(), b.getEndTime()));
        }
        db.query("""
                select r.id, e.date_examen, e.heure_debut, e.heure_fin from examens e
                join study_rooms r on r.name=e.salle where e.date_examen between ? and ?
                """, rs -> { slots.add(new Slot(rs.getInt(1),rs.getDate(2).toLocalDate(),rs.getTime(3).toLocalTime().getHour(),
                        null,"APPROVED",rs.getTime(3).toLocalTime(),rs.getTime(4).toLocalTime())); },first,last);
        db.query("""
                select r.id,t.jour,t.heure_debut,t.heure_fin from emploi_du_temps t join study_rooms r on r.name=t.salle
                """, rs -> {
            for (var day=first; !day.isAfter(last); day=day.plusDays(1)) {
                if (RoomAdminServiceImpl.frenchDay(day).equals(rs.getString(2))) {
                    var start=rs.getTime(3).toLocalTime();
                    slots.add(new Slot(rs.getInt(1),day,start.getHour(),null,"APPROVED",start,rs.getTime(4).toLocalTime()));
                }
            }
        });
        return new RoomCalendar(user.getName(), user.getRole(), window.now(), BookingWindow.DAYS,
                BookingWindow.OPEN, BookingWindow.CLOSE, new Schedule(catalog, slots));
    }

    @Override
    @Transactional
    public void reserve(int userId, BookingRequest request) {
        if (!new BookingWindow(LocalDateTime.now(clock)).allows(request.day(), request.start(), request.end())) {
            throw ApiException.invalid("Créneau invalide ou déjà commencé.");
        }
        Room room = rooms.findLockedById(request.room()).orElse(null);
        if (room == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Salle introuvable.");
        }
        users.findLockedById(userId).orElseThrow(() -> ApiException.invalid("Utilisateur introuvable."));
        equipment.validate(room.getId(), request.getEquipment());
        var start = request.start();
        var end = request.end();
        if (!room.isBookable() || request.getGroupSize() > room.getCapacity()
                || bookings.approvedConflicts(room.getId(), userId, request.day(), start, end) > 0
                || bookings.pendingUserConflicts(userId, request.day(), start, end) > 0
                || bookings.timetableConflicts(room.getId(), RoomAdminServiceImpl.frenchDay(request.day()), start, end) > 0
                || bookings.examConflicts(room.getId(), request.day(), start, end) > 0) {
            throw new ApiException(HttpStatus.CONFLICT, "Salle indisponible pour cette demande.");
        }
        Booking booking = new Booking(request.room(), userId, request.day(), start.getHour());
        booking.setStartTime(start);
        booking.setEndTime(end);
        booking.setEndHour(end.getHour());
        booking.setGroupSize(request.getGroupSize());
        bookings.saveAndFlush(booking);
        equipment.record(booking.getId(), request.getEquipment());
        notifications.notify(null, RoleEnum.ADMINISTRATEUR, "BOOKING_PENDING", "Demande de salle",
                room.getName() + " · " + request.day(), "/reservations-salles#demande-" + booking.getId());
    }

    @Override
    @Transactional
    public void cancel(int userId, int bookingId) {
        var now = LocalDateTime.now(clock);
        if (bookings.cancel(bookingId, userId, now.toLocalDate(), now.toLocalTime()) == 0) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Réservation introuvable ou déjà commencée.");
        }
    }
}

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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RoomServiceImpl implements RoomService {
    private final RoomRepository rooms;
    private final BookingRepository bookings;
    private final Clock clock;

    @Override
    public RoomCalendar calendar(CampusPrincipal user) {
        var window = new BookingWindow(LocalDateTime.now(clock));
        var catalog = rooms.findAll(Sort.by("id")).stream()
                .map(r -> new RoomInfo(r.getId(), r.getName(), r.getLocation(), r.getCapacity(), r.getEquipment()))
                .toList();
        var slots = bookings.findByDayBetweenOrderByDayAscStartHourAsc(
                        window.today(), window.today().plusDays(BookingWindow.DAYS - 1)).stream()
                .map(b -> new Slot(b.getRoomId(), b.getDay(), b.getStartHour(),
                        b.getUserId() == user.getId() ? b.getId() : null))
                .toList();
        return new RoomCalendar(user.getName(), user.getRole(), window.now(), BookingWindow.DAYS,
                BookingWindow.OPEN, BookingWindow.CLOSE, new Schedule(catalog, slots));
    }

    @Override
    @Transactional
    public void reserve(int userId, BookingRequest request) {
        if (!new BookingWindow(LocalDateTime.now(clock)).allows(request.day(), request.hour())) {
            throw ApiException.invalid("Créneau invalide ou déjà commencé.");
        }
        if (!rooms.existsById(request.room())) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Salle introuvable.");
        }
        try {
            // Let the two database constraints arbitrate concurrent requests.
            bookings.saveAndFlush(new Booking(request.room(), userId, request.day(), request.hour()));
        } catch (DataIntegrityViolationException ex) {
            if (ex.getMostSpecificCause() instanceof SQLException sql && "23505".equals(sql.getSQLState())) {
                throw new ApiException(HttpStatus.CONFLICT, "La salle ou votre créneau est déjà réservé.");
            }
            throw ex;
        }
    }

    @Override
    @Transactional
    public void cancel(int userId, int bookingId) {
        var now = LocalDateTime.now(clock);
        if (bookings.cancel(bookingId, userId, now.toLocalDate(), now.getHour()) == 0) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Réservation introuvable ou déjà commencée.");
        }
    }
}

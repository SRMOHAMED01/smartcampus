package ma.ensa.smartcampus.services;

import ma.ensa.smartcampus.dto.*;
import ma.ensa.smartcampus.security.CampusPrincipal;

public interface RoomService {
    RoomCalendar calendar(CampusPrincipal user);
    void reserve(int userId, BookingRequest request);
    void cancel(int userId, int bookingId);
}

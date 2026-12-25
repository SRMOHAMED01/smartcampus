package ma.ensa.smartcampus.services;

import ma.ensa.smartcampus.dto.RoomBookingAdminResponse;

import java.util.List;

public interface RoomAdminService {
    List<RoomBookingAdminResponse> bookings(String status, Integer roomId);
    void approve(int bookingId);
    void reject(int bookingId, String reason);
    void expirePending();
}

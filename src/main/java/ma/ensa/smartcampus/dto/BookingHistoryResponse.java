package ma.ensa.smartcampus.dto;

public record BookingHistoryResponse(int bookingId, int room, String name, java.time.LocalDate day,
                                     java.time.LocalTime start, java.time.LocalTime end, String status, String reason, String purpose) {}

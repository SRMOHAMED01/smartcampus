package ma.ensa.smartcampus.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import ma.ensa.smartcampus.model.BookingStatus;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RoomBookingAdminResponse {
    private Integer id;
    private Integer roomId;
    private String room;
    private Integer userId;
    private String requester;
    private LocalDate day;
    private Integer start;
    private Integer end;
    private java.time.LocalTime startTime;
    private java.time.LocalTime endTime;
    private Integer groupSize;
    private BookingStatus status;
    private String rejectionReason;
    private String purpose;
    private java.util.Map<Integer,Integer> equipment;
}

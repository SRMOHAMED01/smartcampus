package ma.ensa.smartcampus.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data @NoArgsConstructor @AllArgsConstructor
public class AdminRoomResponse {
    private Integer id;
    private String name;
    private String location;
    private Integer capacity;
    private String equipment;
    private boolean bookable;
}

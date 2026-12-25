package ma.ensa.smartcampus.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "study_rooms")
@Getter
@Setter
public class Room {
    @Id
    private Integer id;
    private String name;
    private String location;
    private int capacity;
    private String equipment;
    private boolean bookable = true;
}

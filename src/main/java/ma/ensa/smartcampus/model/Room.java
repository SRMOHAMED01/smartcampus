package ma.ensa.smartcampus.model;

import jakarta.persistence.*;
import lombok.Getter;

@Entity
@Table(name = "study_rooms")
@Getter
public class Room {
    @Id
    private Integer id;
    private String name;
    private String location;
    private int capacity;
    private String equipment;
}

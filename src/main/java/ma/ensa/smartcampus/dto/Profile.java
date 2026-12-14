package ma.ensa.smartcampus.dto;

import ma.ensa.smartcampus.model.Role;
import java.time.LocalDateTime;

public record Profile(int id, String name, Role role, String program, String group, LocalDateTime now) {}

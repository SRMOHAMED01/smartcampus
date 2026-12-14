package ma.ensa.smartcampus.services;

import ma.ensa.smartcampus.dto.*;
import ma.ensa.smartcampus.security.CampusPrincipal;

public interface DashboardService {
    Dashboard load(CampusPrincipal user);
}

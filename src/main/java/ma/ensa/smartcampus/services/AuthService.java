package ma.ensa.smartcampus.services;

import org.springframework.security.core.userdetails.UserDetailsService;
import ma.ensa.smartcampus.dto.Profile;
import ma.ensa.smartcampus.security.CampusPrincipal;

public interface AuthService extends UserDetailsService {
    Profile profile(CampusPrincipal principal);
}

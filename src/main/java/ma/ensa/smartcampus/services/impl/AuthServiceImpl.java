package ma.ensa.smartcampus.services.impl;

import lombok.RequiredArgsConstructor;
import ma.ensa.smartcampus.mappers.DtoMapper;
import ma.ensa.smartcampus.dto.Profile;
import ma.ensa.smartcampus.repositories.UserRepository;
import ma.ensa.smartcampus.security.CampusPrincipal;
import ma.ensa.smartcampus.services.AuthService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {
    private final UserRepository users;
    private final Clock clock;
    private final DtoMapper dtoMapper;

    @Override
    @Transactional(readOnly = true)
    public CampusPrincipal loadUserByUsername(String username) {
        String email = username.strip().toLowerCase(Locale.ROOT);
        if (email.length() > 255 || !email.matches("[a-z0-9_.+-]+@usms[.]ac[.]ma")) {
            throw new UsernameNotFoundException("Adresse invalide");
        }
        return users.findByEmailIgnoreCase(email)
                .filter(user -> user.isActive() && user.getRole() != null)
                .map(CampusPrincipal::new)
                .orElseThrow(() -> new UsernameNotFoundException("Compte inconnu"));
    }

    @Override
    public Profile profile(CampusPrincipal user) {
        return dtoMapper.toProfile(user, LocalDateTime.now(clock));
    }
}

package ma.ensa.smartcampus.services.impl;

import lombok.RequiredArgsConstructor;
import ma.ensa.smartcampus.dto.Message;
import ma.ensa.smartcampus.exception.ApiException;
import ma.ensa.smartcampus.repositories.SettingRepository;
import ma.ensa.smartcampus.repositories.UserRepository;
import ma.ensa.smartcampus.security.CampusPrincipal;
import ma.ensa.smartcampus.services.AccountService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class AccountServiceImpl implements AccountService {
    private final UserRepository users;
    private final SettingRepository settings;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public Message changePassword(CampusPrincipal user, String currentPassword, String newPassword) {
        currentPassword = currentPassword == null ? "" : currentPassword;
        newPassword = newPassword == null ? "" : newPassword;
        String stored = users.findPasswordById(user.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Utilisateur introuvable."));
        if (!passwordEncoder.matches(currentPassword, stored)) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Mot de passe actuel incorrect.");
        }
        int minimum = settings.findById("password_min_length")
                .map(setting -> parse(setting.getValue(), 10))
                .orElse(10);
        if (newPassword.length() < minimum) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Le nouveau mot de passe doit contenir au moins " + minimum + " caractères.");
        }
        if (newPassword.equalsIgnoreCase(user.getUsername())) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Le mot de passe ne doit pas être égal à l'identifiant.");
        }
        users.updatePasswordAndResetFailures(user.getId(), passwordEncoder.encode(newPassword));
        return new Message("Mot de passe modifié.");
    }

    private int parse(String value, int defaultValue) {
        try {
            return Integer.parseInt(value);
        } catch (RuntimeException ex) {
            return defaultValue;
        }
    }
}

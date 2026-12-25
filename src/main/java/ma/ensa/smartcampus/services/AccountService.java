package ma.ensa.smartcampus.services;

import ma.ensa.smartcampus.security.CampusPrincipal;
import ma.ensa.smartcampus.dto.Message;

public interface AccountService {
    Message changePassword(CampusPrincipal user, String currentPassword, String newPassword);
}

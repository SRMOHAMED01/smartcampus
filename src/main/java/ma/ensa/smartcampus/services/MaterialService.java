package ma.ensa.smartcampus.services;

import java.io.IOException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import ma.ensa.smartcampus.dto.MaterialResponse;
import ma.ensa.smartcampus.exception.ApiException;
import ma.ensa.smartcampus.model.RoleEnum;
import ma.ensa.smartcampus.repositories.MaterialRepository;
import ma.ensa.smartcampus.security.CampusPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class MaterialService {
    private final MaterialRepository materials;

    public List<MaterialResponse> list(CampusPrincipal user) {
        return materials.list(user.getId(), user.getRole() == RoleEnum.PROFESSEUR);
    }

    public void upload(CampusPrincipal user, int course, MultipartFile file) throws IOException {
        String name = file.getOriginalFilename();
        if (file.isEmpty() || file.getSize()>5242880 || name == null || name.isBlank() || name.length()>255)
            throw ApiException.invalid("Document invalide ou supérieur à 5 Mio.");
        if (!materials.insert(user.getId(), course, name, file.getBytes()))
            throw new ApiException(HttpStatus.FORBIDDEN,"Ce cours ne vous appartient pas.");
    }

    public MaterialRepository.Document download(CampusPrincipal user, int id) {
        return materials.find(user.getId(), user.getRole() == RoleEnum.PROFESSEUR, id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,"Document introuvable."));
    }
}

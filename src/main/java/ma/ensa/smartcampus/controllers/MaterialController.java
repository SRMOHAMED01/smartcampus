package ma.ensa.smartcampus.controllers;

import java.io.IOException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import ma.ensa.smartcampus.dto.Message;
import ma.ensa.smartcampus.dto.MaterialResponse;
import ma.ensa.smartcampus.services.MaterialService;
import ma.ensa.smartcampus.security.CampusPrincipal;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/materials")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('PROFESSEUR','ETUDIANT')")
public class MaterialController {
    private final MaterialService materials;

    @GetMapping
    public List<MaterialResponse> list(@AuthenticationPrincipal CampusPrincipal user) {
        return materials.list(user);
    }

    @PostMapping("/{course}")
    @PreAuthorize("hasRole('PROFESSEUR')")
    public Message upload(@AuthenticationPrincipal CampusPrincipal user,@PathVariable int course,
                          @RequestParam MultipartFile file) throws IOException {
        materials.upload(user, course, file);
        return new Message("Document ajouté.");
    }

    @GetMapping("/{id}")
    public ResponseEntity<byte[]> download(@AuthenticationPrincipal CampusPrincipal user,@PathVariable int id) {
        var file = materials.download(user, id);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header("Content-Disposition", ContentDisposition.attachment()
                        .filename(file.filename(), java.nio.charset.StandardCharsets.UTF_8).build().toString())
                .body(file.content());
    }
}

package ma.ensa.smartcampus.controllers;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import ma.ensa.smartcampus.dto.AdminImportResult;
import ma.ensa.smartcampus.security.CampusPrincipal;
import ma.ensa.smartcampus.services.CsvService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor
public class CsvController {
    private final CsvService csv;
    @GetMapping("/api/v1/imports/{kind}/template")
    public ResponseEntity<byte[]> template(@AuthenticationPrincipal CampusPrincipal actor,@PathVariable String kind) {
        return ResponseEntity.ok().header("Content-Type","text/csv;charset=UTF-8")
                .header("Content-Disposition","attachment; filename=modele.csv")
                .body(("\uFEFF" + csv.header(actor,kind) + "\r\n").getBytes(StandardCharsets.UTF_8));
    }
    @PostMapping("/api/v1/imports/{kind}")
    public CsvService.Preview process(@AuthenticationPrincipal CampusPrincipal actor,@PathVariable String kind,
                                      @RequestParam boolean commit,@RequestParam MultipartFile file) throws IOException {
        if (file.getSize()>262144) throw ma.ensa.smartcampus.exception.ApiException.invalid("Maximum 256 Kio.");
        return csv.process(actor,kind,file.getBytes(),commit);
    }
    @PostMapping("/api/v1/admin/users/import")
    public AdminImportResult legacy(@AuthenticationPrincipal CampusPrincipal actor,@RequestBody String body) {
        var result = csv.process(actor,"users",body.getBytes(StandardCharsets.UTF_8),true);
        return new AdminImportResult(result.imported(),result.errors());
    }
}

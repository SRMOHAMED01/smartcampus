package ma.ensa.smartcampus.controllers;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import ma.ensa.smartcampus.dto.Message;
import ma.ensa.smartcampus.exception.ApiException;
import ma.ensa.smartcampus.model.RoleEnum;
import ma.ensa.smartcampus.security.CampusPrincipal;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/materials")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('PROFESSEUR','ETUDIANT')")
public class MaterialController {
    private final JdbcTemplate db;

    private String scope(CampusPrincipal user) {
        return user.getRole() == RoleEnum.PROFESSEUR ? "c.prof_id=?" :
                "exists(select 1 from inscriptions i where i.cours_id=c.id and i.etudiant_id=?)";
    }

    @GetMapping
    public List<Map<String,Object>> list(@AuthenticationPrincipal CampusPrincipal user) {
        return db.queryForList("""
                select c.id as course,c.intitule,m.id,m.filename from cours c
                left join course_materials m on m.course_id=c.id where
                """ + scope(user) + " order by c.intitule,m.id desc",user.getId());
    }

    @PostMapping("/{course}")
    @PreAuthorize("hasRole('PROFESSEUR')")
    public Message upload(@AuthenticationPrincipal CampusPrincipal user,@PathVariable int course,
                          @RequestParam MultipartFile file) throws IOException {
        String name = file.getOriginalFilename();
        if (file.isEmpty() || file.getSize()>5242880 || name == null || name.isBlank() || name.length()>255)
            throw ApiException.invalid("Document invalide ou supérieur à 5 Mio.");
        if (db.update("""
                insert into course_materials(course_id,filename,content)
                select id,?,? from cours where id=? and prof_id=?
                """,name,file.getBytes(),course,user.getId())!=1)
            throw new ApiException(HttpStatus.FORBIDDEN,"Ce cours ne vous appartient pas.");
        return new Message("Document ajouté.");
    }

    @GetMapping("/{id}")
    public ResponseEntity<byte[]> download(@AuthenticationPrincipal CampusPrincipal user,@PathVariable int id) {
        var result = db.query("select m.filename,m.content from course_materials m join cours c on c.id=m.course_id where m.id=? and " +
                scope(user),(rs,row) -> ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header("Content-Disposition",ContentDisposition.attachment().filename(rs.getString(1),java.nio.charset.StandardCharsets.UTF_8).build().toString())
                .body(rs.getBytes(2)),id,user.getId());
        return result.stream().findFirst().orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,"Document introuvable."));
    }
}

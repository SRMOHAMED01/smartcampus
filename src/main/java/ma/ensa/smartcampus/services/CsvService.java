package ma.ensa.smartcampus.services;

import com.opencsv.CSVReaderBuilder;
import com.opencsv.RFC4180ParserBuilder;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import ma.ensa.smartcampus.dto.*;
import ma.ensa.smartcampus.dto.AdminDtos.*;
import ma.ensa.smartcampus.exception.ApiException;
import ma.ensa.smartcampus.model.*;
import ma.ensa.smartcampus.repositories.*;
import ma.ensa.smartcampus.security.CampusPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;

@Service
@RequiredArgsConstructor
public class CsvService {
    private final AdminService admins;
    private final AcademicService academics;
    private final AcademicRepository academic;
    private final AuditLogRepository audits;
    private final PlatformTransactionManager transactions;
    private final EntityManager entities;
    private final JdbcTemplate db;

    private static final Map<String,String> headers = Map.of(
        "users","email,password,role,nom,prenom,filiere,groupe",
        "students","email,password,nom,prenom,filiere,groupe",
        "rooms","name,location,capacity",
        "timetable","courseId,day,start,end,room,type,group",
        "exams","courseId,program,group,date,start,end,room,type",
        "grades","course,student,cc,tp,exam,result",
        "absences","session,student,date,status"
    );

    public String header(CampusPrincipal actor,String kind) {
        boolean professor = Set.of("grades","absences").contains(kind);
        if (!headers.containsKey(kind) || actor.getRole() != (professor ? RoleEnum.PROFESSEUR : RoleEnum.ADMINISTRATEUR))
            throw new ApiException(HttpStatus.FORBIDDEN,"Import non autorisé.");
        return headers.get(kind);
    }

    public record Preview(List<List<String>> rows,List<String> errors,int imported) {}
    public Preview process(CampusPrincipal actor,String kind,byte[] bytes,boolean commit) {
        String header = header(actor,kind);
        if (bytes.length == 0 || bytes.length > 262144) throw ApiException.invalid("Fichier vide ou supérieur à 256 Kio.");
        String csv;
        try { csv = StandardCharsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(bytes)).toString(); }
        catch (java.nio.charset.CharacterCodingException ex) { throw ApiException.invalid("Encodage UTF-8 requis."); }
        if (csv.startsWith("\uFEFF")) csv = csv.substring(1);
        char separator = csv.lines().findFirst().orElse("").contains(";") ? ';' : ',';
        List<String[]> data;
        try (var reader = new CSVReaderBuilder(new StringReader(csv)).withCSVParser(
                new RFC4180ParserBuilder().withSeparator(separator).build()).build()) {
            data = reader.readAll();
        } catch (Exception ex) { throw ApiException.invalid("CSV illisible."); }
        if (data.size() < 2 || data.size() > 501 || !Arrays.equals(data.remove(0),header.split(",")))
            throw ApiException.invalid("Utilisez le modèle fourni et entre 1 et 500 lignes.");
        List<List<String>> preview = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        Set<List<String>> seen = new HashSet<>();
        String[] keys = header.split(",");
        var transaction = new TransactionTemplate(transactions);
        List<Map<String,String>> records = new ArrayList<>();
        for (int index=0; index<data.size(); index++) {
            String[] cells = data.get(index);
            Map<String,String> row = new LinkedHashMap<>();
            List<String> display = new ArrayList<>();
            for (int i=0;i<cells.length;i++) display.add(i<keys.length && keys[i].equals("password") ? "••••" : cells[i]);
            preview.add(display);
            try {
                if (cells.length != keys.length) throw ApiException.invalid("Nombre de colonnes incorrect.");
                for (int i=0;i<keys.length;i++) {
                    String value = cells[i].strip();
                    if (value.matches("(?s)^[=+@-].*") || cells[i].startsWith("\t") || value.indexOf('\0') >= 0)
                        throw ApiException.invalid("Formule ou caractère interdit.");
                    row.put(keys[i],value);
                }
                if (!seen.add(identity(kind,row))) throw ApiException.invalid("Doublon dans le fichier.");
                transaction.executeWithoutResult(tx -> {
                    apply(actor,kind,row);
                    entities.flush();
                    tx.setRollbackOnly();
                });
                records.add(row);
            } catch (RuntimeException ex) {
                errors.add("Ligne " + (index+2) + " · " + (ex instanceof ApiException ? ex.getMessage() : "Valeurs invalides ou en conflit."));
            }
        }
        if (!commit || !errors.isEmpty()) return new Preview(preview,errors,0);
        transaction.executeWithoutResult(tx -> {
            for (var row : records) apply(actor,kind,row);
            audits.save(new AuditLog(actor.getId(),"IMPORT",kind,null,records.size()+" lignes"));
            entities.flush();
        });
        return new Preview(preview,List.of(),records.size());
    }

    private List<String> identity(String kind,Map<String,String> r) {
        return switch(kind) {
            case "users","students" -> List.of(r.get("email").toLowerCase(Locale.ROOT));
            case "rooms" -> List.of(r.get("name").toLowerCase(Locale.ROOT));
            case "grades" -> List.of(r.get("course"),r.get("student"));
            case "absences" -> List.of(r.get("session"),r.get("student"),r.get("date"));
            case "exams" -> List.of(r.get("room"),r.get("date"),r.get("start"));
            default -> List.of(r.get("room"),r.get("day"),r.get("start"));
        };
    }

    private void apply(CampusPrincipal actor,String kind,Map<String,String> r) {
        switch(kind) {
            case "users","students" -> admins.createUser(actor,new UserRequest(r.get("email"),r.get("password"),
                kind.equals("students") ? "ETUDIANT" : r.get("role"),r.get("nom"),r.get("prenom"),r.get("filiere"),r.get("groupe")));
            case "rooms" -> {
                if (r.get("name").isBlank() || r.get("location").isBlank() ||
                    db.queryForObject("select count(*) from study_rooms where lower(name)=lower(?)",Integer.class,r.get("name"))>0)
                    throw ApiException.invalid("Salle vide ou déjà existante.");
                admins.createRoom(actor,new RoomRequest(r.get("name"),r.get("location"),Integer.valueOf(r.get("capacity")),"",true));
            }
            case "timetable","exams" -> {
                var start = LocalTime.parse(r.get("start")); var end = LocalTime.parse(r.get("end"));
                if (!start.isBefore(end)) throw ApiException.invalid("Horaire invalide.");
                int course = Integer.parseInt(r.get("courseId"));
                if (kind.equals("exams")) admins.createExam(actor,new ExamRequest(course,r.get("program"),r.get("group"),
                    LocalDate.parse(r.get("date")),start,end,r.get("room"),r.get("type")));
                else admins.createTimetable(actor,new TimetableRequest(course,r.get("day"),start,end,r.get("room"),r.get("type"),r.get("group")));
            }
            case "grades" -> academics.saveGrade(actor,new GradeRequest(Integer.valueOf(r.get("course")),Integer.valueOf(r.get("student")),
                    r.get("cc"),r.get("tp"),r.get("exam"),r.get("result"),"NORMALE"));
            case "absences" -> academics.saveAttendance(actor,new AttendanceRequest(Integer.valueOf(r.get("session")),Integer.valueOf(r.get("student")),
                    LocalDate.parse(r.get("date")),r.get("status")));
            default -> throw ApiException.invalid("Import inconnu.");
        }
    }
}

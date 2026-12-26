package ma.ensa.smartcampus.services;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import ma.ensa.smartcampus.exception.ApiException;
import ma.ensa.smartcampus.model.AuditLog;
import ma.ensa.smartcampus.repositories.AuditLogRepository;
import ma.ensa.smartcampus.security.CampusPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CatalogService {
    private final JdbcTemplate db;
    private final AuditLogRepository audits;

    // Columns come only from these application descriptors. Request values are bound parameters.
    private record Column(String key, String sql, String type) {
        Object parse(Object value) {
            if (value == null || value.toString().isBlank()) return null;
            try {
                return switch (type) {
                    case "id" -> Integer.valueOf(value.toString());
                    case "date" -> LocalDate.parse(value.toString());
                    case "time" -> LocalTime.parse(value.toString());
                    case "boolean" -> Boolean.TRUE.equals(value);
                    default -> value.toString().strip();
                };
            } catch (RuntimeException ex) { throw ApiException.invalid("Valeur invalide pour " + key); }
        }
    }
    private record Resource(String table, List<Column> columns) {}
    private static Resource spec(String table, String fields) {
        List<Column> columns = new ArrayList<>();
        for (String field : fields.split(" ")) {
            String[] parts = field.split(":");
            columns.add(new Column(parts[0], parts.length > 1 ? parts[1] : parts[0], parts.length > 2 ? parts[2] : "text"));
        }
        return new Resource(table,columns);
    }
    private static final Map<String,Resource> catalog = Map.ofEntries(
        Map.entry("timetable",spec("emploi_du_temps","courseId:cours_id:id day:jour start:heure_debut:time end:heure_fin:time room:salle type:type_seance group:groupe")),
        Map.entry("exams",spec("examens","courseId:cours_id:id program:filiere group:groupe date:date_examen:date start:heure_debut:time end:heure_fin:time room:salle type:type_examen")),
        Map.entry("meetings",spec("reunions","teacherId:prof_id:id title:titre description participants date:date_reunion:date start:heure_debut:time end:heure_fin:time room:salle")),
        Map.entry("announcements",spec("annonces","title:titre content:contenu target:cible")),
        Map.entry("academic-years",spec("academic_years","name active:active:boolean")),
        Map.entry("semesters",spec("semesters","academicYearId:academic_year_id:id name active:active:boolean")),
        Map.entry("programs",spec("programs","name")),
        Map.entry("student-groups",spec("student_groups","programId:program_id:id name")),
        Map.entry("equipment",spec("equipment_types","name")),
        Map.entry("rooms",spec("study_rooms","name location capacity:capacity:id equipment bookable:bookable:boolean")),
        Map.entry("courses",spec("cours","intitule code filiere semestre teacherId:prof_id:id"))
    );

    private Resource resource(String key) {
        Resource r = catalog.get(key);
        if (r == null) throw new ApiException(HttpStatus.NOT_FOUND,"Rubrique inconnue.");
        return r;
    }

    public List<Map<String,Object>> list(String key) {
        Resource r = resource(key);
        String fields = r.columns.stream().map(c -> c.sql + " as \"" + c.key + "\"").collect(Collectors.joining(","));
        return db.queryForList("select id," + fields + " from " + r.table + " order by id");
    }

    @Transactional
    public void update(CampusPrincipal actor,String key,int id,Map<String,Object> values) {
        Resource r = resource(key);
        if (key.equals("courses") || key.equals("rooms")) throw ApiException.invalid("Utilisez le formulaire dédié.");
        if (values.containsKey("start") && values.containsKey("end") &&
                !LocalTime.parse(values.get("start").toString()).isBefore(LocalTime.parse(values.get("end").toString())))
            throw ApiException.invalid("Horaire invalide.");
        List<Object> args = new ArrayList<>();
        List<String> assignments = new ArrayList<>();
        for (Column c : r.columns) {
            if (!values.containsKey(c.key)) continue;
            args.add(c.parse(values.get(c.key)));
            assignments.add(c.sql + "=?");
        }
        if (assignments.isEmpty()) throw ApiException.invalid("Aucune modification.");
        args.add(id);
        if (db.update("update " + r.table + " set " + String.join(",",assignments) + " where id=?", args.toArray()) != 1)
            throw ApiException.invalid("Enregistrement introuvable.");
        audit(actor,"UPDATE",key,id);
    }

    @Transactional
    public void createEquipment(CampusPrincipal actor,String name) {
        if (name == null || name.isBlank()) throw ApiException.invalid("Nom requis.");
        int id = db.queryForObject("insert into equipment_types(name) values (?) returning id",Integer.class,name.strip());
        audit(actor,"CREATE","equipment",id);
    }

    @Transactional
    public void delete(CampusPrincipal actor,String key,int id) {
        Resource r = resource(key);
        if (db.queryForList("select id from " + r.table + " where id=? for update",id).isEmpty())
            throw ApiException.invalid("Enregistrement introuvable.");
        String dependency = switch (key) {
            case "courses" -> "select 1 from notes where cours_id=? union all select 1 from inscriptions where cours_id=? union all select 1 from emploi_du_temps where cours_id=? union all select 1 from examens where cours_id=? union all select 1 from grade_history where course_id=?";
            case "timetable" -> "select 1 from attendance where session_id=? union all select 1 from absence_justifications where session_id=?";
            case "rooms" -> "select 1 from room_bookings where room_id=?";
            case "academic-years" -> "select 1 from semesters where academic_year_id=?";
            case "programs" -> "select 1 from student_groups where program_id=?";
            default -> null;
        };
        if (dependency != null && !db.queryForList(dependency,Collections.nCopies((int)dependency.chars().filter(c -> c=='?').count(),id).toArray()).isEmpty())
            throw new ApiException(HttpStatus.CONFLICT,"Suppression impossible. Cet élément est lié à des dossiers existants.");
        db.update("delete from " + r.table + " where id=?",id);
        audit(actor,"DELETE",key,id);
    }

    private void audit(CampusPrincipal actor,String action,String key,int id) {
        audits.save(new AuditLog(actor.getId(),action,key,String.valueOf(id),null));
    }
}

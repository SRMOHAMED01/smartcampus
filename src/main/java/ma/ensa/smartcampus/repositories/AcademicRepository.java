package ma.ensa.smartcampus.repositories;

import ma.ensa.smartcampus.model.Course;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface AcademicRepository extends JpaRepository<Course, Integer> {
    interface GradeRow {
        Integer getCourse();
        String getTitle();
        Integer getStudent();
        String getNom();
        String getPrenom();
        String getGroupe();
        BigDecimal getCc();
        BigDecimal getTp();
        BigDecimal getExam();
        BigDecimal getResult();
        Integer getAbsent();
        Integer getJustified();
        Boolean getPublished();
    }

    @Query(value = """
            SELECT c.id AS course, c.intitule AS title, u.id AS student, u.nom, u.prenom, u.groupe,
                   n.note_cc AS cc, n.note_tp AS tp, n.note_examen AS exam, n.note_finale AS result,
                   COALESCE(SUM(CASE WHEN a.status = 'Absent' THEN 1 ELSE 0 END), 0) AS absent,
                   COALESCE(SUM(CASE WHEN a.status = 'Justifié' THEN 1 ELSE 0 END), 0) AS justified,
                   n.published
            FROM cours c JOIN inscriptions i ON i.cours_id = c.id JOIN users u ON u.id = i.etudiant_id
            LEFT JOIN notes n ON n.cours_id = c.id AND n.etudiant_id = u.id
            LEFT JOIN emploi_du_temps edt ON edt.cours_id = c.id
            LEFT JOIN attendance a ON a.session_id = edt.id AND a.student_id = u.id
            WHERE c.prof_id = :teacherId
            GROUP BY c.id, c.intitule, u.id, u.nom, u.prenom, u.groupe,
                     n.note_cc, n.note_tp, n.note_examen, n.note_finale, n.published
            ORDER BY c.intitule, u.nom, u.prenom
            """, nativeQuery = true)
    List<GradeRow> teacherGrades(@Param("teacherId") int teacherId);

    @Query(value = """
            SELECT c.id AS course, c.intitule AS title, u.id AS student, u.nom, u.prenom, u.groupe,
                   n.note_cc AS cc, n.note_tp AS tp, n.note_examen AS exam, n.note_finale AS result,
                   COALESCE(SUM(CASE WHEN a.status = 'Absent' THEN 1 ELSE 0 END), 0) AS absent,
                   COALESCE(SUM(CASE WHEN a.status = 'Justifié' THEN 1 ELSE 0 END), 0) AS justified
            FROM inscriptions i JOIN cours c ON c.id = i.cours_id JOIN users u ON u.id = i.etudiant_id
            LEFT JOIN notes n ON n.cours_id = c.id AND n.etudiant_id = u.id
            LEFT JOIN emploi_du_temps edt ON edt.cours_id = c.id
            LEFT JOIN attendance a ON a.session_id = edt.id AND a.student_id = u.id
            WHERE i.etudiant_id = :studentId AND n.published = true
            GROUP BY c.id, c.intitule, u.id, u.nom, u.prenom, u.groupe,
                     n.note_cc, n.note_tp, n.note_examen, n.note_finale, n.published
            ORDER BY c.intitule
            """, nativeQuery = true)
    List<GradeRow> studentGrades(@Param("studentId") int studentId);

    interface AbsenceRow {
        Integer getSession();
        Integer getCourse();
        String getTitle();
        LocalDate getHeldOn();
        String getStatus();
        String getNom();
        String getPrenom();
    }

    @Query(value = """
            SELECT edt.id AS session, c.id AS course, c.intitule AS title, a.held_on AS "heldOn",
                   a.status, u.nom, u.prenom
            FROM attendance a
            JOIN emploi_du_temps edt ON edt.id = a.session_id
            JOIN cours c ON c.id = edt.cours_id
            JOIN users u ON u.id = a.student_id
            WHERE a.student_id = :studentId
            ORDER BY a.held_on DESC, edt.heure_debut DESC
            """, nativeQuery = true)
    List<AbsenceRow> studentAbsences(@Param("studentId") int studentId);

    @Query(value = """
            SELECT COUNT(*) FROM cours c JOIN inscriptions i ON i.cours_id = c.id
            WHERE c.id = :courseId AND c.prof_id = :teacherId AND i.etudiant_id = :studentId
            """, nativeQuery = true)
    int gradeOwnershipCount(@Param("courseId") int courseId, @Param("teacherId") int teacherId,
                            @Param("studentId") int studentId);

    @Modifying
    @Query(value = """
            INSERT INTO notes(etudiant_id, cours_id, note_cc, note_tp, note_examen, note_finale, published, session_type)
            VALUES (:studentId, :courseId, :cc, :tp, :exam, :result, false, :sessionType)
            ON CONFLICT (etudiant_id, cours_id)
            DO UPDATE SET note_cc = EXCLUDED.note_cc, note_tp = EXCLUDED.note_tp,
                          note_examen = EXCLUDED.note_examen, note_finale = EXCLUDED.note_finale,
                          published = false, session_type = EXCLUDED.session_type
            """, nativeQuery = true)
    void saveGrade(@Param("studentId") int studentId, @Param("courseId") int courseId,
                   @Param("cc") BigDecimal cc, @Param("tp") BigDecimal tp,
                   @Param("exam") BigDecimal exam, @Param("result") BigDecimal result,
                   @Param("sessionType") String sessionType);

    @Modifying
    @Query(value = """
            UPDATE notes SET published=true
            WHERE etudiant_id=:studentId AND cours_id=:courseId
            """, nativeQuery = true)
    void publishGrade(@Param("studentId") int studentId, @Param("courseId") int courseId);

    @Modifying
    @Query(value = """
            UPDATE notes SET note_cc=:cc, note_tp=:tp, note_examen=:exam, note_finale=:result, published=false
            WHERE etudiant_id=:studentId AND cours_id=:courseId
            """, nativeQuery = true)
    void correctGrade(@Param("studentId") int studentId, @Param("courseId") int courseId,
                      @Param("cc") BigDecimal cc, @Param("tp") BigDecimal tp,
                      @Param("exam") BigDecimal exam, @Param("result") BigDecimal result);

    @Modifying
    @Query(value = """
            INSERT INTO grade_history(student_id,course_id,changed_by,reason,new_cc,new_tp,new_exam,new_result)
            VALUES (:studentId,:courseId,:changedBy,:reason,:cc,:tp,:exam,:result)
            """, nativeQuery = true)
    void logGradeCorrection(@Param("studentId") int studentId, @Param("courseId") int courseId,
                            @Param("changedBy") int changedBy, @Param("reason") String reason,
                            @Param("cc") BigDecimal cc, @Param("tp") BigDecimal tp,
                            @Param("exam") BigDecimal exam, @Param("result") BigDecimal result);

    @Query(value = """
            SELECT c.id FROM emploi_du_temps edt JOIN cours c ON c.id=edt.cours_id
            WHERE edt.id=:sessionId
            """, nativeQuery = true)
    Integer courseIdBySession(@Param("sessionId") int sessionId);

    @Query(value = """
            SELECT COUNT(*) FROM attendance a
            JOIN emploi_du_temps edt ON edt.id=a.session_id
            JOIN cours c ON c.id=edt.cours_id
            WHERE a.student_id=:studentId AND c.id=:courseId AND a.status='Absent'
            """, nativeQuery = true)
    int unjustifiedAbsences(@Param("studentId") int studentId, @Param("courseId") int courseId);

    @Query(value = """
            SELECT COUNT(*) FROM attendance
            WHERE student_id=:studentId AND session_id=:sessionId AND held_on=:heldOn AND status='Absent'
            """, nativeQuery = true)
    int attendanceStatus(@Param("studentId") int studentId, @Param("sessionId") int sessionId,
                         @Param("heldOn") LocalDate heldOn);

    interface WeekRow {
        Integer getId();
        String getJour();
        Object getHeure_debut();
        Object getHeure_fin();
        String getSalle();
        String getType_seance();
        String getGroupe();
        String getIntitule();
        String getFiliere();
        Integer getStudent();
        String getNom();
        String getPrenom();
        String getClasse();
        String getProf();
        String getStatus();
    }

    @Query(value = """
            SELECT edt.id, edt.jour, edt.heure_debut, edt.heure_fin, edt.salle,
                   edt.type_seance, edt.groupe, c.intitule, c.filiere,
                   u.id AS student, u.nom, u.prenom, u.groupe AS classe, a.status, NULL AS prof
            FROM emploi_du_temps edt JOIN cours c ON c.id = edt.cours_id
            JOIN inscriptions i ON i.cours_id = c.id JOIN users u ON u.id = i.etudiant_id
            LEFT JOIN attendance a ON a.session_id = edt.id AND a.student_id = u.id
              AND a.held_on BETWEEN :monday AND :sunday
            WHERE c.prof_id = :teacherId
              AND (edt.groupe IS NULL OR edt.groupe = u.groupe)
            ORDER BY edt.jour, edt.heure_debut, u.nom, u.prenom
            """, nativeQuery = true)
    List<WeekRow> teacherWeek(int teacherId, LocalDate monday, LocalDate sunday);

    @Query(value = """
            SELECT edt.id, edt.jour, edt.heure_debut, edt.heure_fin, edt.salle,
                   edt.type_seance, edt.groupe, c.intitule, c.filiere,
                   CONCAT(p.prenom, ' ', p.nom) AS prof, a.status,
                   i.etudiant_id AS student, NULL AS nom, NULL AS prenom, NULL AS classe
            FROM emploi_du_temps edt JOIN cours c ON c.id = edt.cours_id
            JOIN inscriptions i ON i.cours_id = c.id LEFT JOIN users p ON p.id = c.prof_id
            LEFT JOIN attendance a ON a.session_id = edt.id AND a.student_id = i.etudiant_id
              AND a.held_on BETWEEN :monday AND :sunday
            WHERE i.etudiant_id = :studentId AND (edt.groupe IS NULL OR edt.groupe = :studentGroup)
            ORDER BY edt.jour, edt.heure_debut
            """, nativeQuery = true)
    List<WeekRow> studentWeek(@Param("studentId") int studentId,
                              @Param("studentGroup") String studentGroup, LocalDate monday, LocalDate sunday);

    @Query(value = """
            SELECT edt.id, edt.jour, edt.heure_debut, edt.heure_fin, edt.salle,
                   edt.type_seance, edt.groupe, c.intitule, c.filiere,
                   CONCAT(p.prenom, ' ', p.nom) AS prof, NULL AS status,
                   NULL AS student, NULL AS nom, NULL AS prenom, NULL AS classe
            FROM emploi_du_temps edt JOIN cours c ON c.id = edt.cours_id
            LEFT JOIN users p ON p.id = c.prof_id
            ORDER BY edt.jour, edt.heure_debut
            """, nativeQuery = true)
    List<WeekRow> adminWeek();

    @Query(value = """
            SELECT COUNT(*) FROM emploi_du_temps edt JOIN cours c ON c.id = edt.cours_id
            JOIN inscriptions i ON i.cours_id = c.id
            JOIN users student ON student.id = i.etudiant_id
            WHERE (edt.groupe IS NULL OR edt.groupe = student.groupe)
              AND edt.id = :sessionId AND c.prof_id = :teacherId AND i.etudiant_id = :studentId
            """, nativeQuery = true)
    int attendanceOwnershipCount(@Param("sessionId") int sessionId, @Param("teacherId") int teacherId,
                                 @Param("studentId") int studentId);

    @Modifying
    @Query(value = """
            INSERT INTO attendance(session_id, student_id, held_on, status)
            VALUES (:sessionId, :studentId, :heldOn, :status)
            ON CONFLICT (session_id, student_id, held_on)
            DO UPDATE SET status = EXCLUDED.status
            """, nativeQuery = true)
    void saveAttendance(@Param("sessionId") int sessionId, @Param("studentId") int studentId,
                        @Param("heldOn") LocalDate heldOn, @Param("status") String status);
}

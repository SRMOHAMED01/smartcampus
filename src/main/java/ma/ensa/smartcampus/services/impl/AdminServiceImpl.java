package ma.ensa.smartcampus.services.impl;

import lombok.RequiredArgsConstructor;
import ma.ensa.smartcampus.dto.*;
import ma.ensa.smartcampus.dto.AdminDtos.*;
import ma.ensa.smartcampus.exception.ApiException;
import ma.ensa.smartcampus.model.*;
import ma.ensa.smartcampus.repositories.*;
import ma.ensa.smartcampus.security.CampusPrincipal;
import ma.ensa.smartcampus.services.AdminService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.io.BufferedReader;
import java.io.StringReader;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService {
    private final UserRepository users;
    private final CourseRepository courses;
    private final RoomRepository rooms;
    private final SettingRepository settings;
    private final AuditLogRepository audits;
    private final TimetableRepository timetable;
    private final ExamRepository exams;
    private final AnnouncementRepository announcements;
    private final MeetingRepository meetings;
    private final AcademicAdminRepository academicYears;
    private final SemesterRepository semesters;
    private final ProgramRepository programs;
    private final StudentGroupRepository studentGroups;
    private final PasswordEncoder passwordEncoder;

    @Override @Transactional(readOnly=true)
    public List<AdminUserResponse> users() {
        List<AdminUserResponse> result=new ArrayList<>();
        for (User u:users.findAll(Sort.by("nom","prenom"))) {
            result.add(userView(u));
        }
        return result;
    }

    @Override @Transactional
    public AdminUserResponse createUser(CampusPrincipal actor, UserRequest r) {
        validateUser(r.getEmail(),r.getRole(),r.getPassword());
        if(users.findByEmailIgnoreCase(r.getEmail()).isPresent()) throw new ApiException(HttpStatus.CONFLICT,"Adresse déjà utilisée.");
        User u=new User(); u.setEmail(r.getEmail().strip().toLowerCase(Locale.ROOT)); u.setPassword(passwordEncoder.encode(r.getPassword()));
        u.setRole(RoleEnum.valueOf(r.getRole())); u.setNom(r.getNom()); u.setPrenom(r.getPrenom()); u.setFiliere(r.getFiliere()); u.setGroupe(r.getGroupe());
        u.setActive(true); u=users.save(u); audit(actor,"CREATE","USER",String.valueOf(u.getId()),"Compte créé");
        return userView(u);
    }

    @Override @Transactional
    public AdminUserResponse updateUser(CampusPrincipal actor,int id,UserUpdateRequest r) {
        User u=users.findById(id).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Utilisateur introuvable."));
        if(r.getEmail()!=null) u.setEmail(r.getEmail().strip().toLowerCase(Locale.ROOT));
        if(r.getRole()!=null) u.setRole(RoleEnum.valueOf(r.getRole()));
        u.setNom(r.getNom()); u.setPrenom(r.getPrenom()); u.setFiliere(r.getFiliere()); u.setGroupe(r.getGroupe());
        u=users.save(u); audit(actor,"UPDATE","USER",String.valueOf(id),"Profil utilisateur modifié");
        return userView(u);
    }

    @Override @Transactional
    public void deactivateUser(CampusPrincipal actor,int id) {
        User u=users.findById(id).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Utilisateur introuvable."));
        u.setActive(false); users.save(u); audit(actor,"DEACTIVATE","USER",String.valueOf(id),"Compte désactivé");
    }

    @Override @Transactional
    public void reactivateUser(CampusPrincipal actor,int id) {
        User u=users.findById(id).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Utilisateur introuvable."));
        u.setActive(true); users.save(u); audit(actor,"REACTIVATE","USER",String.valueOf(id),"Compte réactivé");
    }

    @Override @Transactional
    public void resetPassword(CampusPrincipal actor,int id,String password) {
        if(password==null || password.length()<10) throw ApiException.invalid("Mot de passe trop court.");
        User u=users.findById(id).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Utilisateur introuvable."));
        u.setPassword(passwordEncoder.encode(password)); u.setFailedAttempts(0); u.setLockedUntil(null); users.save(u);
        audit(actor,"RESET_PASSWORD","USER",String.valueOf(id),"Mot de passe réinitialisé");
    }

    @Override @Transactional(readOnly=true)
    public List<AdminCourseResponse> courses() {
        List<AdminCourseResponse> out=new ArrayList<>();
        for(Course c:courses.findAll(Sort.by("intitule"))) {
            out.add(courseView(c));
        } return out;
    }

    @Override @Transactional
    public AdminCourseResponse createCourse(CampusPrincipal actor,CourseRequest r) {
        Course c=new Course(); applyCourse(c,r); c=courses.save(c); audit(actor,"CREATE","COURSE",String.valueOf(c.getId()),"Cours créé");
        return courseView(c);
    }

    @Override @Transactional
    public AdminCourseResponse updateCourse(CampusPrincipal actor,int id,CourseRequest r) {
        Course c=courses.findById(id).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Cours introuvable."));
        applyCourse(c,r); c=courses.save(c); audit(actor,"UPDATE","COURSE",String.valueOf(id),"Cours modifié");
        return courseView(c);
    }

    @Override @Transactional(readOnly=true)
    public List<AdminRoomResponse> rooms() {
        List<AdminRoomResponse> out=new ArrayList<>();
        for(Room r:rooms.findAll(Sort.by("id"))) {
            out.add(roomView(r));
        } return out;
    }

    @Override @Transactional
    public AdminRoomResponse createRoom(CampusPrincipal actor,RoomRequest r) {
        int nextId=rooms.findAll().stream().mapToInt(Room::getId).max().orElse(0)+1;
        Room room=new Room(); room.setId(nextId); applyRoom(room,r); room=rooms.save(room); audit(actor,"CREATE","ROOM",String.valueOf(room.getId()),"Salle créée");
        return roomView(room);
    }

    @Override @Transactional
    public AdminRoomResponse updateRoom(CampusPrincipal actor,int id,RoomRequest r) {
        Room room=rooms.findById(id).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Salle introuvable."));
        applyRoom(room,r); room=rooms.save(room); audit(actor,"UPDATE","ROOM",String.valueOf(id),"Salle modifiée");
        return roomView(room);
    }

    @Override @Transactional
    public Message setSetting(CampusPrincipal actor,SettingRequest r) {
        Setting s=settings.findById(r.getKey()).orElseGet(Setting::new);
        s.setSettingKey(r.getKey()); s.setValue(r.getValue()); settings.save(s);
        audit(actor,"UPDATE","SETTING",r.getKey(),"Valeur modifiée");
        return new Message("Paramètre enregistré.");
    }

    @Override @Transactional(readOnly=true)
    public List<AdminSettingResponse> settings() {
        List<AdminSettingResponse> result=new ArrayList<>();
        for(Setting setting:settings.findAll(Sort.by("settingKey"))) {
            result.add(new AdminSettingResponse(setting.getSettingKey(), Objects.toString(setting.getValue(),"")));
        }
        return result;
    }

    @Override @Transactional(readOnly=true)
    public Page<AuditLog> audit(int page,int size) { return audits.findAllByOrderByCreatedAtDesc(PageRequest.of(Math.max(page,0),Math.min(size,100))); }

    @Override @Transactional
    public AdminImportResult importUsers(CampusPrincipal actor,String csv) {
        int imported=0; List<String> errors=new ArrayList<>();
        try(BufferedReader reader=new BufferedReader(new StringReader(csv==null?"":csv))){
            String header=reader.readLine();
            if(header==null) return new AdminImportResult(0,List.of("CSV vide"));
            String[] columns=header.split(",");
            Map<String,Integer> index=new LinkedHashMap<>();
            for(int i=0;i<columns.length;i++) index.put(columns[i].trim().toLowerCase(Locale.ROOT),i);
            if(!index.containsKey("email")||!index.containsKey("role"))
                return new AdminImportResult(0,List.of("Colonnes email et role requises"));
            String line; int row=1;
            while((line=reader.readLine())!=null){
                row++; String[] values=line.split(",",-1);
                try{
                    String email=value(values,index,"email").trim().toLowerCase(Locale.ROOT);
                    String role=value(values,index,"role").trim();
                    String password=value(values,index,"password");
                    if(password.isBlank()) password="ChangeMe!2026";
                    if(email.isBlank()||users.findByEmailIgnoreCase(email).isPresent()) throw new IllegalArgumentException("email invalide ou déjà utilisé");
                    createUser(actor,new UserRequest(email,password,role,value(values,index,"nom"),value(values,index,"prenom"),
                            value(values,index,"filiere"),value(values,index,"groupe")));
                    imported++;
                }catch(Exception ex){errors.add("Ligne "+row+": "+ex.getMessage());}
            }
        }catch(Exception ex){errors.add(ex.getMessage());}
        audit(actor,"IMPORT","USER","CSV",imported+" utilisateurs importés");
        return new AdminImportResult(imported,errors);
    }

    @Override @Transactional
    public AdminCreatedResponse createTimetable(CampusPrincipal actor,TimetableRequest r) {
        Course course=courses.findById(r.getCourseId()).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Cours introuvable."));
        for(TimetableSession existing:timetable.findByJourAndSalle(r.getDay(),r.getRoom())){
            if(overlaps(existing.getHeureDebut(),existing.getHeureFin(),r.getStart(),r.getEnd()))
                throw new ApiException(HttpStatus.CONFLICT,"Conflit de salle.");
        }
        TimetableSession s=new TimetableSession(); s.setCourse(course); s.setJour(r.getDay().toUpperCase(Locale.ROOT));
        s.setHeureDebut(r.getStart()); s.setHeureFin(r.getEnd()); s.setSalle(r.getRoom()); s.setTypeSeance(r.getType()); s.setGroupe(r.getGroup());
        s=timetable.save(s); audit(actor,"CREATE","TIMETABLE",String.valueOf(s.getId()),"Séance créée");
        return new AdminCreatedResponse(s.getId(),null,null,s.getJour(),null,s.getSalle(),null,null,null);
    }

    @Override @Transactional
    public AdminCreatedResponse createExam(CampusPrincipal actor,ExamRequest r) {
        Course course=courses.findById(r.getCourseId()).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Cours introuvable."));
        for(Exam exam:exams.findAll()) if(exam.getSalle()!=null&&exam.getSalle().equalsIgnoreCase(r.getRoom())&&exam.getDateExamen()!=null&&exam.getDateExamen().equals(r.getDate())
                && overlaps(exam.getHeureDebut(),exam.getHeureFin(),r.getStart(),r.getEnd()))
            throw new ApiException(HttpStatus.CONFLICT,"Conflit de salle d'examen.");
        Exam exam=new Exam(); exam.setCourse(course); exam.setFiliere(r.getProgram()); exam.setGroupe(r.getGroup());
        exam.setDateExamen(r.getDate()); exam.setHeureDebut(r.getStart()); exam.setHeureFin(r.getEnd()); exam.setSalle(r.getRoom()); exam.setTypeExamen(r.getType());
        exam=exams.save(exam); audit(actor,"CREATE","EXAM",String.valueOf(exam.getId()),"Examen créé");
        return new AdminCreatedResponse(exam.getId(),null,null,null,exam.getDateExamen().toString(),exam.getSalle(),null,null,null);
    }

    @Override @Transactional
    public AdminCreatedResponse createAnnouncement(CampusPrincipal actor,AnnouncementRequest r) {
        Announcement a=new Announcement(); a.setAuthor(users.findById(actor.getId()).orElse(null)); a.setTitre(r.getTitle());
        a.setContenu(r.getContent()); a.setCible(r.getTarget()); a.setDateCreation(LocalDateTime.now());
        a=announcements.save(a); audit(actor,"CREATE","ANNOUNCEMENT",String.valueOf(a.getId()),"Annonce créée");
        return new AdminCreatedResponse(a.getId(),null,a.getTitre(),null,null,null,null,null,null);
    }

    @Override @Transactional
    public AdminCreatedResponse createMeeting(CampusPrincipal actor,MeetingRequest r) {
        Meeting m=new Meeting(); m.setTeacher(r.getTeacherId()==null?null:users.findById(r.getTeacherId()).orElse(null));
        m.setTitre(r.getTitle());m.setDescription(r.getDescription());m.setParticipants(r.getParticipants());m.setDateReunion(r.getDate());
        m.setHeureDebut(r.getStart());m.setHeureFin(r.getEnd());m.setSalle(r.getRoom());
        m=meetings.save(m);audit(actor,"CREATE","MEETING",String.valueOf(m.getId()),"Réunion créée");
        return new AdminCreatedResponse(m.getId(),null,m.getTitre(),null,null,null,null,null,null);
    }

    @Override @Transactional
    public AdminCreatedResponse createAcademicYear(CampusPrincipal actor,AcademicYearRequest r) {
        AcademicYear y=new AcademicYear(); y.setName(r.getName()); y.setActive(r.isActive()); y=academicYears.save(y);
        audit(actor,"CREATE","ACADEMIC_YEAR",String.valueOf(y.getId()),"Année académique créée");
        return new AdminCreatedResponse(y.getId(),y.getName(),null,null,null,null,y.isActive(),null,null);
    }
    @Override @Transactional
    public AdminCreatedResponse createSemester(CampusPrincipal actor,SemesterRequest r) {
        Semester s=new Semester(); s.setAcademicYearId(r.getAcademicYearId()); s.setName(r.getName()); s.setActive(r.isActive()); s=semesters.save(s);
        audit(actor,"CREATE","SEMESTER",String.valueOf(s.getId()),"Semestre créé");
        return new AdminCreatedResponse(s.getId(),s.getName(),null,null,null,null,s.isActive(),s.getAcademicYearId(),null);
    }
    @Override @Transactional
    public AdminCreatedResponse createProgram(CampusPrincipal actor,ProgramRequest r) {
        Program p=new Program(); p.setName(r.getName()); p=programs.save(p);
        audit(actor,"CREATE","PROGRAM",String.valueOf(p.getId()),"Filière créée");
        return new AdminCreatedResponse(p.getId(),p.getName(),null,null,null,null,null,null,null);
    }
    @Override @Transactional
    public AdminCreatedResponse createStudentGroup(CampusPrincipal actor,StudentGroupRequest r) {
        StudentGroup g=new StudentGroup(); g.setName(r.getName()); g.setProgramId(r.getProgramId()); g=studentGroups.save(g);
        audit(actor,"CREATE","STUDENT_GROUP",String.valueOf(g.getId()),"Groupe créé");
        return new AdminCreatedResponse(g.getId(),g.getName(),null,null,null,null,null,null,g.getProgramId());
    }

    private boolean overlaps(java.time.LocalTime aStart,java.time.LocalTime aEnd,java.time.LocalTime bStart,java.time.LocalTime bEnd){
        return aStart.isBefore(bEnd)&&bStart.isBefore(aEnd);
    }
    private String value(String[] values,Map<String,Integer> index,String key){Integer i=index.get(key);return i==null||i>=values.length?"":values[i].trim();}

    private void applyCourse(Course c,CourseRequest r) {
        c.setIntitule(r.getIntitule()); c.setCode(r.getCode()); c.setFiliere(r.getFiliere()); c.setSemestre(r.getSemestre());
        c.setTeacher(r.getTeacherId()==null?null:users.findById(r.getTeacherId()).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Professeur introuvable.")));
    }
    private void applyRoom(Room r,RoomRequest q) {
        if(q.getCapacity()==null||q.getCapacity()<1) throw ApiException.invalid("Capacité invalide.");
        r.setName(q.getName());r.setLocation(q.getLocation());r.setCapacity(q.getCapacity());r.setEquipment(q.getEquipment());r.setBookable(q.isBookable());
    }
    private AdminCourseResponse courseView(Course c){
        return new AdminCourseResponse(c.getId(),c.getIntitule(),c.getCode(),c.getFiliere(),c.getSemestre(),
                c.getTeacher()==null?null:c.getTeacher().getId(),c.getTeacher()==null?null:c.getTeacher().fullName());
    }
    private AdminRoomResponse roomView(Room r){
        return new AdminRoomResponse(r.getId(),r.getName(),r.getLocation(),r.getCapacity(),r.getEquipment(),r.isBookable());
    }
    private AdminUserResponse userView(User u){
        return new AdminUserResponse(u.getId(),u.getEmail(),u.getRole(),u.getNom(),u.getPrenom(),
                u.getFiliere(),u.getGroupe(),u.isActive());
    }
    private void validateUser(String email,String role,String password){
        if(email==null||email.isBlank())throw ApiException.invalid("Adresse requise.");
        try{RoleEnum.valueOf(role);}catch(Exception ex){throw ApiException.invalid("Rôle invalide.");}
        if(password==null||password.length()<10)throw ApiException.invalid("Mot de passe trop court.");
    }
    private void audit(CampusPrincipal actor,String action,String type,String id,String details){audits.save(new AuditLog(actor.getId(),action,type,id,details));}
}

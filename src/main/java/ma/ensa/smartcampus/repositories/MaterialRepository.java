package ma.ensa.smartcampus.repositories;

import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import ma.ensa.smartcampus.dto.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MaterialRepository {
    private final JdbcTemplate db;

    public record Document(String filename, byte[] content) {}

    private String scope(boolean professor) {
        return professor ? "c.prof_id=?" :
                "exists(select 1 from inscriptions i where i.cours_id=c.id and i.etudiant_id=?)";
    }

    public List<MaterialResponse> list(int user, boolean professor) {
        return db.query("""
                select c.id, c.intitule, m.id, m.filename from cours c
                left join course_materials m on m.course_id=c.id where
                """ + scope(professor) + " order by c.intitule,m.id desc",
                (rs,row) -> new MaterialResponse(rs.getInt(1), rs.getString(2),
                        rs.getObject(3,Integer.class), rs.getString(4)), user);
    }

    public boolean insert(int user, int course, String name, byte[] content) {
        return db.update("""
                insert into course_materials(course_id,filename,content)
                select id,?,? from cours where id=? and prof_id=?
                """, name, content, course, user) == 1;
    }

    public Optional<Document> find(int user, boolean professor, int id) {
        return db.query("select m.filename,m.content from course_materials m join cours c on c.id=m.course_id where m.id=? and " +
                scope(professor), (rs,row) -> new Document(rs.getString(1),rs.getBytes(2)), id, user)
                .stream().findFirst();
    }
}

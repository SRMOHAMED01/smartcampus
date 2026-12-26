package ma.ensa.smartcampus.services;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import ma.ensa.smartcampus.exception.ApiException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class EquipmentService {
    private final JdbcTemplate db;

    public List<Map<String,Object>> types() {
        return db.queryForList("select id,name from equipment_types order by name");
    }

    public Map<Integer,Integer> room(int id) {
        return quantities("select equipment_id,quantity from room_equipment where room_id=?", id);
    }

    public Map<Integer,Integer> booking(int id) {
        return quantities("select equipment_id,quantity from booking_equipment where booking_id=?", id);
    }

    private Map<Integer,Integer> quantities(String sql, int id) {
        Map<Integer,Integer> result = new LinkedHashMap<>();
        db.query(sql, rs -> { result.put(rs.getInt(1),rs.getInt(2)); }, id);
        return result;
    }

    public void validate(int room, Map<Integer,Integer> needs) {
        if (needs == null) throw ApiException.invalid("Équipements invalides.");
        var available = room(room);
        for (var item : needs.entrySet()) {
            if (item.getValue() == null || item.getValue() < 1 || available.getOrDefault(item.getKey(),0) < item.getValue()) {
                throw ApiException.invalid("Équipement indisponible en quantité suffisante.");
            }
        }
    }

    public void record(int booking, Map<Integer,Integer> needs) {
        needs.forEach((id,n) -> db.update("insert into booking_equipment values (?,?,?)", booking,id,n));
    }

    @Transactional
    public void assign(int room, Map<Integer,Integer> quantities) {
        if (db.queryForList("select id from study_rooms where id=? for update",room).isEmpty())
            throw ApiException.invalid("Salle introuvable.");
        db.update("delete from room_equipment where room_id=?", room);
        quantities.forEach((id,n) -> {
            if (n == null || n < 1) throw ApiException.invalid("Quantité invalide.");
            db.update("insert into room_equipment values (?,?,?)",room,id,n);
        });
    }
}

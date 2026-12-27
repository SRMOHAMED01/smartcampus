package ma.ensa.smartcampus.repositories;

import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import ma.ensa.smartcampus.dto.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class EquipmentRepository {
    private final JdbcTemplate db;

    public List<EquipmentResponse> types() {
        return db.query("select id,name from equipment_types order by name",
                (rs,row) -> new EquipmentResponse(rs.getInt(1),rs.getString(2)));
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

    public void record(int booking, Map<Integer,Integer> needs) {
        needs.forEach((id,n) -> db.update("insert into booking_equipment values (?,?,?)", booking,id,n));
    }

    public boolean lock(int room) {
        return !db.queryForList("select id from study_rooms where id=? for update",room).isEmpty();
    }

    public void replace(int room, Map<Integer,Integer> quantities) {
        db.update("delete from room_equipment where room_id=?", room);
        quantities.forEach((id,n) -> db.update("insert into room_equipment values (?,?,?)",room,id,n));
    }
}

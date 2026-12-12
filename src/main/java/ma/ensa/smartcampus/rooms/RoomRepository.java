package ma.ensa.smartcampus.rooms;

import ma.ensa.smartcampus.util.DBUtil;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class RoomRepository {
    record Room(int id, String name, String location, int capacity, String equipment) {}
    record Slot(int room, String day, int hour, Integer bookingId) {}
    record Schedule(List<Room> rooms, List<Slot> slots) {}

    public Schedule schedule(int user, BookingWindow window) throws SQLException {
        var rooms = new ArrayList<Room>();
        var slots = new ArrayList<Slot>();
        try (var db = DBUtil.getConnection();
             var catalog = db.prepareStatement("SELECT id, name, location, capacity, equipment FROM study_rooms ORDER BY id");
             var bookings = db.prepareStatement("""
                     SELECT room_id, day, start_hour, CASE WHEN user_id = ? THEN id END AS mine
                     FROM room_bookings WHERE day >= ? AND day < ? ORDER BY day, start_hour
                     """)) {
            try (var rs = catalog.executeQuery()) {
                while (rs.next()) {
                    rooms.add(new Room(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getInt(4), rs.getString(5)));
                }
            }
            bookings.setInt(1, user);
            bookings.setObject(2, window.today());
            bookings.setObject(3, window.today().plusDays(BookingWindow.DAYS));
            try (var rs = bookings.executeQuery()) {
                while (rs.next()) {
                    slots.add(new Slot(rs.getInt(1), rs.getString(2), rs.getInt(3), rs.getObject(4, Integer.class)));
                }
            }
        }
        return new Schedule(rooms, slots);
    }

    public boolean reserve(int user, int room, LocalDate day, int hour) throws SQLException {
        // Both uniqueness constraints are enforced atomically, including concurrent requests.
        try (var db = DBUtil.getConnection();
             var ps = db.prepareStatement("""
                     INSERT INTO room_bookings (user_id, room_id, day, start_hour)
                     SELECT ?, id, ?, ? FROM study_rooms WHERE id = ? ON CONFLICT DO NOTHING
                     """)) {
            ps.setInt(1, user);
            ps.setObject(2, day);
            ps.setInt(3, hour);
            ps.setInt(4, room);
            return ps.executeUpdate() == 1;
        }
    }

    public boolean cancel(int user, int booking, BookingWindow window) throws SQLException {
        try (var db = DBUtil.getConnection();
             var ps = db.prepareStatement("""
                     DELETE FROM room_bookings WHERE id = ? AND user_id = ?
                       AND (day, start_hour) > (?, ?)
                     """)) {
            ps.setInt(1, booking);
            ps.setInt(2, user);
            ps.setObject(3, window.today());
            ps.setInt(4, window.now().getHour());
            return ps.executeUpdate() == 1;
        }
    }
}

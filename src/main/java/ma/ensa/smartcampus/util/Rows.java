package ma.ensa.smartcampus.util;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Read projections with explicit column names and JSON-compatible scalar values. */
public final class Rows {
    private Rows() {}

    public static List<Map<String, Object>> query(Connection db, String sql, Object... parameters)
            throws SQLException {
        var rows = new ArrayList<Map<String, Object>>();
        try (var ps = db.prepareStatement(sql)) {
            for (int i = 0; i < parameters.length; i++) ps.setObject(i + 1, parameters[i]);
            try (var rs = ps.executeQuery()) {
                var meta = rs.getMetaData();
                while (rs.next()) {
                    var row = new LinkedHashMap<String, Object>();
                    for (int i = 1; i <= meta.getColumnCount(); i++) {
                        row.put(meta.getColumnLabel(i), rs.getObject(i));
                    }
                    rows.add(row);
                }
            }
        }
        return rows;
    }
}

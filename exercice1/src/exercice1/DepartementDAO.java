package exercice1;

import java.sql.*;
import java.util.*;

public class DepartementDAO {

    public static List<Map<String, Object>> getDepartements() throws Exception {
        List<Map<String, Object>> rows = new ArrayList<>();

        Class.forName("org.postgresql.Driver");
        String url = "jdbc:postgresql://132.203.82.236:5432/geofla";
        Connection conn = DriverManager.getConnection(url, "etudiant", "scg");

        Statement st = conn.createStatement();
        ResultSet rs = st.executeQuery("SELECT *, ST_AsText(geom) AS wkt FROM departement");

        ResultSetMetaData md = rs.getMetaData();
        int colCount = md.getColumnCount();

        while (rs.next()) {
            Map<String, Object> row = new HashMap<>();
            for (int i = 1; i <= colCount; i++) {
                row.put(md.getColumnLabel(i), rs.getObject(i));
            }
            rows.add(row);
        }

        rs.close();
        st.close();
        conn.close();

        return rows;
    }
}

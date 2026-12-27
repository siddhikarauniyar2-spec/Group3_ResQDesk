package dao;

import database.DatabaseConnection;
import database.MySqlConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import model.ReportRow;

public class ReportDaoImpl implements ReportDao {

    private final DatabaseConnection db =
            new MySqlConnection();

    @Override
    public List<ReportRow> getAidRequestReport(
            String fromDate,
            String toDate,
            String area) {

        List<ReportRow> rows = new ArrayList<>();

        String sql =
                "SELECT aid_type, "
                + "COUNT(*) AS requests, "
                + "COALESCE(SUM(CASE "
                + "WHEN status = 'Completed' THEN 1 "
                + "ELSE 0 END), 0) AS completed "
                + "FROM aid_requests "
                + "WHERE request_date >= ? "
                + "AND request_date < DATE_ADD(?, INTERVAL 1 DAY) "
                + "AND (? = '' OR area = ?) "
                + "GROUP BY aid_type "
                + "ORDER BY aid_type";

        try (Connection conn = db.openConnection()) {

            if (conn == null) {
                return null;
            }

            try (PreparedStatement stmt =
                    conn.prepareStatement(sql)) {

                stmt.setString(1, fromDate);
                stmt.setString(2, toDate);
                stmt.setString(3, area);
                stmt.setString(4, area);

                try (ResultSet rs = stmt.executeQuery()) {

                    while (rs.next()) {
                        int requests = rs.getInt("requests");
                        int completed = rs.getInt("completed");
                        int pending = requests - completed;

                        rows.add(new ReportRow(
                                rs.getString("aid_type"),
                                requests,
                                completed,
                                pending
                        ));
                    }
                }
            }

            return rows;

        } catch (Exception ex) {
            System.out.println(
                    "Report database error: " + ex.getMessage());
            ex.printStackTrace();
            return null;
        }
    }
}

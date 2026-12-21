/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package dao;
import database.MySqlConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import model.ReportRow;
/**
 * Counts the aid requests for the report. Returns null if the database fails.
 *
 * @author Nawaraj
 */
public class ReportDaoImpl implements ReportDao {
    MySqlConnection mysql = new MySqlConnection();
    @Override
    public List<ReportRow> getAidRequestReport(String fromDate, String toDate, String area) {
        List<ReportRow> rows = new ArrayList<>();
        String sql = "SELECT aid_type, COUNT(*) AS requests, "
                   + "SUM(CASE WHEN status = 'Completed' THEN 1 ELSE 0 END) AS completed "
                   + "FROM aid_requests "
                   + "WHERE request_date >= ? AND request_date < DATE_ADD(?, INTERVAL 1 DAY) "
                   + "AND (? = '' OR area = ?) "
                   + "GROUP BY aid_type ORDER BY aid_type";
        try (Connection conn = mysql.openConnection();
             PreparedStatement pstm = conn.prepareStatement(sql)) {
            pstm.setString(1, fromDate);
            pstm.setString(2, toDate);
            pstm.setString(3, area);
            pstm.setString(4, area);
            try (ResultSet rs = pstm.executeQuery()) {
                while (rs.next()) {
                    int requests = rs.getInt("requests");
                    int completed = rs.getInt("completed");
                    rows.add(new ReportRow(rs.getString("aid_type"), requests, completed, requests - completed));
                }
            }
            return rows;
        } catch (Exception e) {
            System.out.println("Exception: " + e.getMessage());
            return null;
        }
    }
}

package dao;

import database.MySqlConnection;
import model.AidRequest;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class AidRequestDAO {

    private final MySqlConnection db = new MySqlConnection();

    // 1. Add a new relief request
    public boolean addRequest(AidRequest request) {

    String sql = "INSERT INTO aid_requests "
            + "(requester_name, email, aid_type, priority, description, status) "
            + "VALUES (?, ?, ?, ?, ?, ?)";

    try (Connection con = db.openConnection()) {

        if (con == null) {
            return false;
        }

        try (PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setString(1, request.getRequesterName());
            pst.setString(2, request.getEmail());
            pst.setString(3, request.getAidType());
            pst.setString(4, request.getPriority());
            pst.setString(5, request.getDescription());
            pst.setString(6, "Pending");

            return pst.executeUpdate() > 0;
        }

    } catch (SQLException e) {
        System.out.println("Error adding aid request!");
        e.printStackTrace();
        return false;
    }
}

    // 2. Display all relief requests
    public List<AidRequest> getAllRequests() {

        List<AidRequest> requests = new ArrayList<>();

        String sql = "SELECT * FROM aid_requests ORDER BY request_id DESC";

        try (Connection con = db.openConnection()) {

            if (con == null) {
                return requests;
            }

            try (PreparedStatement pst = con.prepareStatement(sql);
                 ResultSet rs = pst.executeQuery()) {

                while (rs.next()) {

                    AidRequest request = new AidRequest();

                    request.setRequestId(rs.getInt("request_id"));
                    request.setRequesterName(rs.getString("requester_name"));
                    request.setEmail(rs.getString("email"));
                    request.setAidType(rs.getString("aid_type"));
                    request.setPriority(rs.getString("priority"));
                    request.setDescription(rs.getString("description"));
                    request.setStatus(rs.getString("status"));

                    requests.add(request);
                }
            }

        } catch (SQLException e) {
            System.out.println("Error retrieving aid requests!");
            e.printStackTrace();
        }

        return requests;
    }

    // 3. Update request status
    public boolean updateStatus(int requestId, String status) {

        String sql = "UPDATE aid_requests SET status = ? WHERE request_id = ?";

        try (Connection con = db.openConnection()) {

            if (con == null) {
                return false;
            }

            try (PreparedStatement pst = con.prepareStatement(sql)) {

                pst.setString(1, status);
                pst.setInt(2, requestId);

                return pst.executeUpdate() > 0;
            }

        } catch (SQLException e) {
            System.out.println("Error updating request status!");
            e.printStackTrace();
            return false;
        }
    }

    // 4. Delete a relief request
    public boolean deleteRequest(int requestId) {

        String sql = "DELETE FROM aid_requests WHERE request_id = ?";

        try (Connection con = db.openConnection()) {

            if (con == null) {
                return false;
            }

            try (PreparedStatement pst = con.prepareStatement(sql)) {

                pst.setInt(1, requestId);

                return pst.executeUpdate() > 0;
            }

        } catch (SQLException e) {
            System.out.println("Error deleting aid request!");
            e.printStackTrace();
            return false;
        }
    }

    // 5. Search requests by requester name
    public List<AidRequest> searchRequests(String keyword) {

        List<AidRequest> requests = new ArrayList<>();

        String sql = "SELECT * FROM aid_requests "
                + "WHERE requester_name LIKE ? ORDER BY request_id DESC";

        try (Connection con = db.openConnection()) {

            if (con == null) {
                return requests;
            }

            try (PreparedStatement pst = con.prepareStatement(sql)) {

                pst.setString(1, "%" + keyword + "%");

                try (ResultSet rs = pst.executeQuery()) {

                    while (rs.next()) {

                        AidRequest request = new AidRequest();

                        request.setRequestId(rs.getInt("request_id"));
                        request.setRequesterName(rs.getString("requester_name"));
                        request.setEmail(rs.getString("email"));
                        request.setAidType(rs.getString("aid_type"));
                        request.setPriority(rs.getString("priority"));
                        request.setDescription(rs.getString("description"));
                        request.setStatus(rs.getString("status"));

                        requests.add(request);
                    }
                }
            }

        } catch (SQLException e) {
            System.out.println("Error searching aid requests!");
            e.printStackTrace();
        }

        return requests;
    }
}
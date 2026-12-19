package dao;

import database.DatabaseConnection;
import database.MySqlConnection;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import model.Shelter;

public class ShelterDAO {

    private final DatabaseConnection db = new MySqlConnection();

    public boolean insert(Shelter s) {
        String sql = "INSERT INTO shelters (shelter_name, area, capacity, occupancy, status) VALUES (?, ?, ?, ?, ?)";
        try (Connection con = db.openConnection()) {
            if (con == null) return false;
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, s.getName());
                ps.setString(2, s.getArea());
                ps.setInt(3, s.getCapacity());
                ps.setInt(4, s.getOccupancy());
                ps.setString(5, s.getStatus());
                return ps.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public List<Shelter> getAll() {
        List<Shelter> list = new ArrayList<>();
        String sql = "SELECT * FROM shelters ORDER BY shelter_id";
        try (Connection con = db.openConnection()) {
            if (con == null) return list;
            try (PreparedStatement ps = con.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Shelter s = new Shelter(rs.getString("shelter_name"), rs.getString("area"),
                            rs.getInt("capacity"), rs.getInt("occupancy"), rs.getString("status"));
                    s.setId(rs.getInt("shelter_id"));
                    list.add(s);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }
}
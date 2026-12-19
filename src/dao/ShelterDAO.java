package dao;

import database.DatabaseConnection;
import database.MySqlConnection;
import model.Shelter;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ShelterDAO {

    private final DatabaseConnection db = new MySqlConnection();

    public boolean insert(Shelter shelter) {

        String sql = "INSERT INTO shelters "
                + "(shelter_name, area, capacity, occupancy, status) "
                + "VALUES (?, ?, ?, ?, ?)";

        try (Connection con = db.openConnection()) {

            if (con == null) {
                return false;
            }

            try (PreparedStatement ps = con.prepareStatement(sql)) {

                ps.setString(1, shelter.getName());
                ps.setString(2, shelter.getArea());
                ps.setInt(3, shelter.getCapacity());
                ps.setInt(4, shelter.getOccupancy());
                ps.setString(5, shelter.getStatus());

                return ps.executeUpdate() > 0;
            }

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public List<Shelter> getAll() {

        List<Shelter> shelters = new ArrayList<>();

        String sql = "SELECT * FROM shelters ORDER BY shelter_id DESC";

        try (Connection con = db.openConnection()) {

            if (con == null) {
                return shelters;
            }

            try (PreparedStatement ps = con.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    Shelter shelter = new Shelter(
                            rs.getString("shelter_name"),
                            rs.getString("area"),
                            rs.getInt("capacity"),
                            rs.getInt("occupancy"),
                            rs.getString("status")
                    );

                    shelter.setId(rs.getInt("shelter_id"));

                    shelters.add(shelter);
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return shelters;
    }
}

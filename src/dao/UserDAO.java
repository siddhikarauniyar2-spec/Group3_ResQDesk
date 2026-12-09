package dao;

import database.DatabaseConnection;
import database.MySqlConnection;
import model.UserData;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class UserDAO {

    private final DatabaseConnection dbConnection;

    public UserDAO() {
        dbConnection = new MySqlConnection();
    }

    public boolean registerUser(UserData user) {

        String sql = "INSERT INTO users "
                   + "(name, email, password, role) "
                   + "VALUES (?, ?, ?, ?)";

        try (Connection con = dbConnection.openConnection()) {

            if (con == null) {
                return false;
            }

            try (PreparedStatement pst = con.prepareStatement(sql)) {

                pst.setString(1, user.getName());
                pst.setString(2, user.getEmail());
                pst.setString(3, user.getPassword());
                pst.setString(4, user.getRole());

                return pst.executeUpdate() > 0;
            }

        } catch (SQLException e) {

            System.out.println("Registration Error: "
                    + e.getMessage());

            return false;
        }
    }
}



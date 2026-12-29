package dao;

import database.DatabaseConnection;
import database.MySqlConnection;
import model.UserData;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;

import org.mindrot.jbcrypt.BCrypt;

public class UserDAO {

    private final DatabaseConnection dbConnection;

    public UserDAO() {
        dbConnection = new MySqlConnection();
    }

    public enum RegistrationResult {
        SUCCESS,
        DUPLICATE_EMAIL,
        FAILED
    }

    public RegistrationResult registerUser(UserData user) {

        String sql = "INSERT INTO users "
                   + "(name, email, password, role) "
                   + "VALUES (?, ?, ?, ?)";

        try (Connection con = dbConnection.openConnection()) {

            if (con == null) {
                return RegistrationResult.FAILED;
            }

            try (PreparedStatement pst = con.prepareStatement(
                    sql, Statement.RETURN_GENERATED_KEYS)) {

                String hashedPassword = BCrypt.hashpw(
                        user.getPassword(),
                        BCrypt.gensalt(12)
                );

                pst.setString(1, user.getName());
                pst.setString(2, user.getEmail());
                pst.setString(3, hashedPassword);
                pst.setString(4, user.getRole());

                int affectedRows = pst.executeUpdate();

                if (affectedRows == 0) {
                    return RegistrationResult.FAILED;
                }

                try (java.sql.ResultSet keys = pst.getGeneratedKeys()) {
                    if (keys.next()) {
                        user.setId(keys.getInt(1));
                    } else {
                        return RegistrationResult.FAILED;
                    }
                }

                return RegistrationResult.SUCCESS;
            }

        } catch (SQLException e) {

            if ("23000".equals(e.getSQLState())
                    && e.getErrorCode() == 1062) {
                return RegistrationResult.DUPLICATE_EMAIL;
            }

            e.printStackTrace();
            return RegistrationResult.FAILED;
        }
    }
}

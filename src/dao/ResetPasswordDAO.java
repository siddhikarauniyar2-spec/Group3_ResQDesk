package dao;

import database.DatabaseConnection;
import database.MySqlConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import org.mindrot.jbcrypt.BCrypt;

public class ResetPasswordDAO {

    private final DatabaseConnection databaseConnection;

    public ResetPasswordDAO() {
        this.databaseConnection = new MySqlConnection();
    }

    public enum ResetResult {
        SUCCESS,
        INVALID_OR_EXPIRED,
        ACCOUNT_NOT_FOUND,
        FAILED
    }

    public ResetResult resetPassword(String token, String newPassword) {

        Connection connection = databaseConnection.openConnection();

        if (connection == null) {
            return ResetResult.FAILED;
        }

        try (connection) {

            connection.setAutoCommit(false);

            String email = null;
            int resetId = -1;

            // 1. Verify the token
            String checkSql =
                    "SELECT id, email FROM password_resets "
                    + "WHERE token = ? AND used = 0 "
                    + "AND expiry > NOW() "
                    + "ORDER BY id DESC LIMIT 1 FOR UPDATE";

            try (PreparedStatement ps =
                    connection.prepareStatement(checkSql)) {

                ps.setString(1, token);

                try (ResultSet rs = ps.executeQuery()) {

                    if (rs.next()) {
                        resetId = rs.getInt("id");
                        email = rs.getString("email");
                    } else {
                        connection.rollback();
                        return ResetResult.INVALID_OR_EXPIRED;
                    }
                }
            }

            // 2. Hash the new password
            String hashedPassword =
                    BCrypt.hashpw(newPassword, BCrypt.gensalt(12));

            // 3. Update the user's password
            String updateSql =
                    "UPDATE users SET password = ? WHERE email = ?";

            try (PreparedStatement ps =
                    connection.prepareStatement(updateSql)) {

                ps.setString(1, hashedPassword);
                ps.setString(2, email);

                int updated = ps.executeUpdate();

                if (updated == 0) {
                    connection.rollback();
                    return ResetResult.ACCOUNT_NOT_FOUND;
                }
            }

            // 4. Invalidate all unused reset tokens for this email
            String usedSql =
                    "UPDATE password_resets SET used = 1 "
                    + "WHERE email = ? AND used = 0";

            try (PreparedStatement ps =
                    connection.prepareStatement(usedSql)) {

                ps.setString(1, email);
                ps.executeUpdate();
            }

            // 5. Save all changes
            connection.commit();

            return ResetResult.SUCCESS;

        } catch (SQLException e) {

            e.printStackTrace();

            try {
                connection.rollback();
            } catch (SQLException ex) {
                ex.printStackTrace();
            }

            return ResetResult.FAILED;
        }
    }
}

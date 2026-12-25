package database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class MySqlConnection implements DatabaseConnection {

    @Override
    public Connection openConnection() {
        String database = "resqdesk_db";
        String username = "root";
        String password = System.getenv("DB_PASSWORD");
        String url = "jdbc:mysql://localhost:3306/" + database
                + "?sslMode=REQUIRED&serverTimezone=Asia/Kathmandu";

        if (password == null) {
            throw new IllegalStateException(
                "DB_PASSWORD environment variable is not set.");
        }

        try {
            return DriverManager.getConnection(url, username, password);
        } catch (SQLException e) {
            throw new RuntimeException("Could not connect to MySQL.", e);
        }
    }
}

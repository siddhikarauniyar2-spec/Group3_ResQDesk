package database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class MySqlConnection implements DatabaseConnection {
    private final String username;
    private final String password;

    public MySqlConnection() {
        this(System.getenv().getOrDefault("DB_USER", "root"), System.getenv("DB_PASSWORD"));
    }

    public MySqlConnection(String username, String password) {
        this.username = username;
        this.password = password;
    }

    @Override
    public Connection openConnection() {
        String url = "jdbc:mysql://localhost:3306/resqdesk_db";
        try {
            return DriverManager.getConnection(url, username, password);
        } catch (SQLException e) {
            System.err.println("MySQL connection failed: " + e.getSQLState());
            return null;
        }
    }
}

package database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class MySqlConnection implements DatabaseConnection {

    @Override
    public Connection openConnection() {
        String password = System.getenv("DB_PASSWORD");
        if (password == null) {
            System.err.println("Set DB_PASSWORD locally before starting ResQDesk.");
            return null;
        }
        String url = "jdbc:mysql://localhost:3306/resqdesk_db?sslMode=REQUIRED&serverTimezone=Asia/Kathmandu";
        try {
            return DriverManager.getConnection(url, "root", password);
        } catch (SQLException ex) {
            System.err.println("MySQL connection failed (SQLState " + ex.getSQLState() + ").");
            return null;
        }
    }
}
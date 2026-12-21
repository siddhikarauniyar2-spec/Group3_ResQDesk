/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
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

        String url = "jdbc:mysql://localhost:3306/" + database;

        try {
            Connection connection = DriverManager.getConnection(
                    url, username, password);

            System.out.println("Database connection successful!");

            return connection;

        } catch (SQLException e) {

            System.out.println("Database connection failed!");
            e.printStackTrace();

            return null;
        }
    }
}

 
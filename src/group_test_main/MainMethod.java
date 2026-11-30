/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package group_test_main;
import database.DatabaseConnection;
import database.MySqlConnection;
import java.sql.Connection;

/**
 *
 * @author siddh
 */
public class MainMethod {
     public static void main(String[] args) {

        DatabaseConnection db = new MySqlConnection();

        Connection con = db.openConnection();

        if (con != null) {
            System.out.println("Connected successfully!");
        }
    }
}


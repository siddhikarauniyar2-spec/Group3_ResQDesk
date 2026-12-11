package database;

import java.sql.Connection;

public class Test {

    public static void main(String[] args) {

        MySqlConnection db = new MySqlConnection();

        Connection con = db.openConnection();

        if (con != null) {
            System.out.println("CONNECTED TO MYSQL SUCCESSFULLY!");

            try {
                con.close();
            } catch (Exception e) {
                e.printStackTrace();
            }
        } else {
            System.out.println("CONNECTION FAILED!");
        }
    }
}
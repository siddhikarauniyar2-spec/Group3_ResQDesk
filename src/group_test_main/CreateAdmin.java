/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package group_test_main;

import controller.AuthController;
import model.Role;

public class CreateAdmin {
    public static void main(String[] args) {
        new AuthController().register("System Admin", "admin@resqdesk.org",
                "admin123".toCharArray(), Role.ADMIN);
        System.out.println("Admin created.");
    }
}
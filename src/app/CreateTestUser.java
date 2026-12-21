/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package app;

import dao.UserDAO;
import model.PasswordUtil;
import model.Role;

public class CreateTestUser {
    public static void main(String[] args) throws Exception {
        new UserDAO().create("Test User", "test@resqdesk.com",
                PasswordUtil.hash("Test@123".toCharArray()), Role.ADMIN);
        System.out.println("User created.");
    }
}

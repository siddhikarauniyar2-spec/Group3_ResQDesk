/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;

public class User {
    private int id;
    private String fullName;
    private String email;
    private String passwordHash;
    private Role role;

    public User(int id, String fullName, String email, String passwordHash, Role role) {
        this.id = id;
        setFullName(fullName);
        setEmail(email);
        setPasswordHash(passwordHash);
        setRole(role);
    }

    // getters
    public int getId() { return id; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public Role getRole() { return role; }

    // setters with validation
    public void setId(int id) { this.id = id; }

    public void setFullName(String fullName) {
        if (fullName == null || fullName.trim().isEmpty())
            throw new IllegalArgumentException("Full name cannot be empty.");
        this.fullName = fullName.trim();
    }

    public void setEmail(String email) {
        if (email == null || !email.trim().matches("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$"))
            throw new IllegalArgumentException("Please enter a valid email address.");
        this.email = email.trim().toLowerCase();
    }

    public void setPasswordHash(String passwordHash) {
        if (passwordHash == null || passwordHash.isEmpty())
            throw new IllegalArgumentException("Password hash cannot be empty.");
        this.passwordHash = passwordHash;
    }

    public void setRole(Role role) {
        if (role == null) throw new IllegalArgumentException("Role is required.");
        this.role = role;
    }
}
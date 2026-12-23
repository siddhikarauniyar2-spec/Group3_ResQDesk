package model;

public class User {
    private int id;
    private String fullName;
    private String email;
    private String passwordHash;
    private Role role;
    private String location;
    private String profilePhoto;
    private boolean notificationsEnabled = true;
    private boolean emailAlerts = true;
    private boolean smsAlerts = false;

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
    public String getLocation() { return location; }
    public String getProfilePhoto() { return profilePhoto; }
    public boolean isNotificationsEnabled() { return notificationsEnabled; }
    public boolean isEmailAlerts() { return emailAlerts; }
    public boolean isSmsAlerts() { return smsAlerts; }

    public String getFirstName() {
        if (fullName == null || fullName.trim().isEmpty()) return "";
        String[] parts = fullName.trim().split("\\s+", 2);
        return parts[0];
    }

    public String getLastName() {
        if (fullName == null || fullName.trim().isEmpty()) return "";
        String[] parts = fullName.trim().split("\\s+", 2);
        return parts.length > 1 ? parts[1] : "";
    }

    public void setFullNameFromParts(String firstName, String lastName) {
        String first = firstName == null ? "" : firstName.trim();
        String last = lastName == null ? "" : lastName.trim();
        setFullName((first + " " + last).trim());
    }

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

    public void setLocation(String location) {
        this.location = (location == null || location.trim().isEmpty()) ? null : location.trim();
    }

    public void setProfilePhoto(String profilePhoto) {
        this.profilePhoto = (profilePhoto == null || profilePhoto.trim().isEmpty()) ? null : profilePhoto.trim();
    }

    public void setNotificationsEnabled(boolean notificationsEnabled) {
        this.notificationsEnabled = notificationsEnabled;
    }

    public void setEmailAlerts(boolean emailAlerts) {
        this.emailAlerts = emailAlerts;
    }

    public void setSmsAlerts(boolean smsAlerts) {
        this.smsAlerts = smsAlerts;
    }
}
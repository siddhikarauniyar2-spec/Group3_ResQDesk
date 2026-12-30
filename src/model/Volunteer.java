package model;

public class Volunteer {

    private int volunteerId;
    private int userId;
    private String fullName;
    private String phone;
    private String email;
    private String location;
    private String skills;
    private String availableDays;
    private String availableTimes;

    public Volunteer() {
    }

    public Volunteer(int userId, String fullName, String phone,
                     String email, String location) {
        this.userId = userId;
        this.fullName = fullName;
        this.phone = phone;
        this.email = email;
        this.location = location;
    }

    public Volunteer(int volunteerId, int userId, String fullName, String phone,
                     String email, String location, String skills,
                     String availableDays, String availableTimes) {
        this.volunteerId = volunteerId;
        this.userId = userId;
        this.fullName = fullName;
        this.phone = phone;
        this.email = email;
        this.location = location;
        this.skills = skills;
        this.availableDays = availableDays;
        this.availableTimes = availableTimes;
    }

    public int getVolunteerId() {
        return volunteerId;
    }

    public void setVolunteerId(int volunteerId) {
        this.volunteerId = volunteerId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getSkills() {
        return skills;
    }

    public void setSkills(String skills) {
        this.skills = skills;
    }

    public String getAvailableDays() {
        return availableDays;
    }

    public void setAvailableDays(String availableDays) {
        this.availableDays = availableDays;
    }

    public String getAvailableTimes() {
        return availableTimes;
    }

    public void setAvailableTimes(String availableTimes) {
        this.availableTimes = availableTimes;
    }

}

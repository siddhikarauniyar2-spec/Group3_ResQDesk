package model;

public record Citizen(int citizenId, String citizenCode, String fullName,
                      String contactNumber, String email, Integer wardNo,
                      boolean demo) {
}

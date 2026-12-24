package model;

import java.time.LocalDate;

public class Incident {

    private int id;
    private String incidentType;
    private LocalDate incidentDate;
    private String ward;
    private int affectedFamilies;
    private int affectedPeople;
    private String severity;

    public Incident() {
    }

    public Incident(String incidentType, LocalDate incidentDate, String ward,
            int affectedFamilies, int affectedPeople, String severity) {
        this.incidentType = incidentType;
        this.incidentDate = incidentDate;
        this.ward = ward;
        this.affectedFamilies = affectedFamilies;
        this.affectedPeople = affectedPeople;
        this.severity = severity;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getIncidentType() {
        return incidentType;
    }

    public void setIncidentType(String incidentType) {
        this.incidentType = incidentType;
    }

    public LocalDate getIncidentDate() {
        return incidentDate;
    }

    public void setIncidentDate(LocalDate incidentDate) {
        this.incidentDate = incidentDate;
    }

    public String getWard() {
        return ward;
    }

    public void setWard(String ward) {
        this.ward = ward;
    }

    public int getAffectedFamilies() {
        return affectedFamilies;
    }

    public void setAffectedFamilies(int affectedFamilies) {
        this.affectedFamilies = affectedFamilies;
    }

    public int getAffectedPeople() {
        return affectedPeople;
    }

    public void setAffectedPeople(int affectedPeople) {
        this.affectedPeople = affectedPeople;
    }

    public String getSeverity() {
        return severity;
    }

    public void setSeverity(String severity) {
        this.severity = severity;
    }
}
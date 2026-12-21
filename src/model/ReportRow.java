/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;
/**
 * One line of the aid requests report.
 *
 * @author Nawaraj
 */
public class ReportRow {
    private String aidType;
    private int requests;
    private int completed;
    private int pending;
    public ReportRow() {
    }
    public ReportRow(String aidType, int requests, int completed, int pending) {
        this.aidType = aidType;
        this.requests = requests;
        this.completed = completed;
        this.pending = pending;
    }
    public String getAidType() { return aidType; }
    public void setAidType(String aidType) { this.aidType = aidType; }
    public int getRequests() { return requests; }
    public void setRequests(int requests) { this.requests = requests; }
    public int getCompleted() { return completed; }
    public void setCompleted(int completed) { this.completed = completed; }
    public int getPending() { return pending; }
    public void setPending(int pending) { this.pending = pending; }
}

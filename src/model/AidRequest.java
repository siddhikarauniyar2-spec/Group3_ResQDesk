package model;

public class AidRequest {

    private int requestId;
    private String requesterName;
    private String email;
    private String location;
    private String aidType;
    private String priority;
    private String description;
    private String status;

    public AidRequest() {
    }

    // Original constructor retained for existing features
    public AidRequest(int requestId, String requesterName,
            String email, String aidType, String priority,
            String description, String status) {

        this.requestId = requestId;
        this.requesterName = requesterName;
        this.email = email;
        this.aidType = aidType;
        this.priority = priority;
        this.description = description;
        this.status = status;
    }

    public String getRequestCategory() {
        return "General Aid Request";
    }

    public int getRequestId() {
        return requestId;
    }

    public void setRequestId(int requestId) {
        this.requestId = requestId;
    }

    public String getRequesterName() {
        return requesterName;
    }

    public void setRequesterName(String requesterName) {
        this.requesterName = requesterName;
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

    public String getAidType() {
        return aidType;
    }

    public void setAidType(String aidType) {
        this.aidType = aidType;
    }

    public String getPriority() {
        return priority;
    }

    public void setPriority(String priority) {
        this.priority = priority;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}

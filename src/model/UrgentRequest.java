package model;

/**
 * One row of the Urgent Aid Requests table.
 *
 * @author Nirjala
 */
public class UrgentRequest {

    private int requestId;
    private String requester;
    private String aidType;
    private String priority;

    public UrgentRequest() {
    }

    public UrgentRequest(int requestId, String requester, String aidType, String priority) {
        this.requestId = requestId;
        this.requester = requester;
        this.aidType = aidType;
        this.priority = priority;
    }

    /** The id as it is shown on the screen, for example AR-001. */
    public String getDisplayId() {
        return String.format("AR-%03d", requestId);
    }

    public int getRequestId() {
        return requestId;
    }

    public void setRequestId(int requestId) {
        this.requestId = requestId;
    }

    public String getRequester() {
        return requester;
    }

    public void setRequester(String requester) {
        this.requester = requester;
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
}

package model;

/**
 * The six numbers on the dashboard cards.
 * A value of -1 means the number could not be read from the database.
 *
 * @author Nirjala
 */
public class DashboardSummary {

    private int activeIncidents = -1;
    private int pendingRequests = -1;
    private int lowStockItems = -1;
    private int shelterSpaceLeft = -1;
    private int volunteers = -1;
    private int itemsDistributed = -1;

    public DashboardSummary() {
    }

    public int getActiveIncidents() {
        return activeIncidents;
    }

    public void setActiveIncidents(int activeIncidents) {
        this.activeIncidents = activeIncidents;
    }

    public int getPendingRequests() {
        return pendingRequests;
    }

    public void setPendingRequests(int pendingRequests) {
        this.pendingRequests = pendingRequests;
    }

    public int getLowStockItems() {
        return lowStockItems;
    }

    public void setLowStockItems(int lowStockItems) {
        this.lowStockItems = lowStockItems;
    }

    public int getShelterSpaceLeft() {
        return shelterSpaceLeft;
    }

    public void setShelterSpaceLeft(int shelterSpaceLeft) {
        this.shelterSpaceLeft = shelterSpaceLeft;
    }

    public int getVolunteers() {
        return volunteers;
    }

    public void setVolunteers(int volunteers) {
        this.volunteers = volunteers;
    }

    public int getItemsDistributed() {
        return itemsDistributed;
    }

    public void setItemsDistributed(int itemsDistributed) {
        this.itemsDistributed = itemsDistributed;
    }
}

package model;

/**
 * One row of the Shelter Occupancy table.
 *
 * @author Nirjala
 */
public class ShelterOccupancy {

    private String shelterName;
    private int occupied;
    private int capacity;
    private String area;
    private String storedStatus;

    public ShelterOccupancy() {
    }

    public ShelterOccupancy(String shelterName, int occupied, int capacity) {
        this.shelterName = shelterName;
        this.occupied = occupied;
        this.capacity = capacity;
    }

    public int getSpaceLeft() {
        return Math.max(0, capacity - occupied);
    }

    /** Same rule as the Shelter page: full at 100%, nearly full from 90%. */
    public String getStatus() {
        if ("Inactive".equalsIgnoreCase(storedStatus)) return "Inactive";
        if (capacity <= 0 || occupied >= capacity) {
            return "Full";
        }
        if (occupied * 100.0 / capacity >= 90) {
            return "Nearly Full";
        }
        return "Available";
    }

    public String getArea() { return area; }
    public void setArea(String area) { this.area = area; }
    public String getStoredStatus() { return storedStatus; }
    public void setStoredStatus(String storedStatus) { this.storedStatus = storedStatus; }

    public String getShelterName() {
        return shelterName;
    }

    public void setShelterName(String shelterName) {
        this.shelterName = shelterName;
    }

    public int getOccupied() {
        return occupied;
    }

    public void setOccupied(int occupied) {
        this.occupied = occupied;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }
}

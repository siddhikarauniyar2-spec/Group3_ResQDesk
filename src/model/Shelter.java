package model;

public class Shelter {

    private int id;
    private String name;
    private String area;
    private int capacity;
    private int occupancy;
    private String status;

    public Shelter() {
    }

    public Shelter(String name, String area, int capacity,
                   int occupancy, String status) {
        this.name = name;
        this.area = area;
        this.capacity = capacity;
        this.occupancy = occupancy;
        this.status = status;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getArea() {
        return area;
    }

    public void setArea(String area) {
        this.area = area;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public int getOccupancy() {
        return occupancy;
    }

    public void setOccupancy(int occupancy) {
        this.occupancy = occupancy;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public int getSpaceLeft() {
        return capacity - occupancy;
    }

    public String getDisplayStatus() {

        if ("Inactive".equalsIgnoreCase(status)) {
            return "Inactive";
        }

        if (capacity <= 0 || occupancy >= capacity) {
            return "Full";
        }

        if ((occupancy * 100.0 / capacity) >= 90) {
            return "Nearly Full";
        }

        return "Available";
    }
}

package model;

import java.time.LocalDate;

public class Donation {
    private int donationId;
    private String donorName;
    private String itemAmount;
    private LocalDate donationDate;
    private String allocatedTo;
    private String status;

    public Donation() {}

    public Donation(String donorName, String itemAmount,
                    LocalDate donationDate, String allocatedTo) {
        this.donorName = donorName;
        this.itemAmount = itemAmount;
        this.donationDate = donationDate;
        this.allocatedTo = (allocatedTo == null || allocatedTo.trim().isEmpty())
                ? null : allocatedTo.trim();
        this.status = (this.allocatedTo == null)
                ? "NOT ALLOCATED" : "ALLOCATED";
    }

    public int getDonationId() { return donationId; }
    public void setDonationId(int donationId) { this.donationId = donationId; }

    public String getDonorName() { return donorName; }
    public void setDonorName(String donorName) { this.donorName = donorName; }

    public String getItemAmount() { return itemAmount; }
    public void setItemAmount(String itemAmount) { this.itemAmount = itemAmount; }

    public LocalDate getDonationDate() { return donationDate; }
    public void setDonationDate(LocalDate donationDate) {
        this.donationDate = donationDate;
    }

    public String getAllocatedTo() { return allocatedTo; }
    public void setAllocatedTo(String allocatedTo) {
        this.allocatedTo = (allocatedTo == null || allocatedTo.trim().isEmpty())
                ? null : allocatedTo.trim();
        this.status = (this.allocatedTo == null)
                ? "NOT ALLOCATED" : "ALLOCATED";
    }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}

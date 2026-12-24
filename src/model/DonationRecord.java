package model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class DonationRecord {
    private int donationId;
    private String donorName;
    private String donorContact;
    private String donationType;
    private String itemName;
    private String unit;
    private BigDecimal quantity;
    private BigDecimal cashAmount;
    private LocalDate donationDate;
    private String notes;
    private LocalDateTime createdAt;

    public DonationRecord() {}

    public DonationRecord(String donorName, String donationType, String itemName, String unit, BigDecimal quantity, BigDecimal cashAmount, LocalDate donationDate, String notes) {
        this.donorName = donorName;
        this.donationType = donationType;
        this.itemName = itemName;
        this.unit = unit;
        this.quantity = quantity;
        this.cashAmount = cashAmount;
        this.donationDate = donationDate;
        this.notes = notes;
    }

    public int getDonationId() { return donationId; }
    public void setDonationId(int donationId) { this.donationId = donationId; }

    public String getDonorName() { return donorName; }
    public void setDonorName(String donorName) { this.donorName = donorName; }

    public String getDonorContact() { return donorContact; }
    public void setDonorContact(String donorContact) { this.donorContact = donorContact; }

    public String getDonationType() { return donationType; }
    public void setDonationType(String donationType) { this.donationType = donationType; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }

    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }

    public BigDecimal getCashAmount() { return cashAmount; }
    public void setCashAmount(BigDecimal cashAmount) { this.cashAmount = cashAmount; }

    public LocalDate getDonationDate() { return donationDate; }
    public void setDonationDate(LocalDate donationDate) { this.donationDate = donationDate; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}

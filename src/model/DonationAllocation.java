package model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** One row from the corresponding Donation database table. */
public class DonationAllocation {
    private int allocationId;
    private int donationId;
    private String allocatedTo;
    private BigDecimal quantity;
    private BigDecimal cashAmount;
    private LocalDate allocationDate;
    private String allocationStatus;
    private LocalDate distributedDate;
    private LocalDateTime createdAt;

    public DonationAllocation() {}

    public DonationAllocation(int donationId, String allocatedTo, BigDecimal quantity, BigDecimal cashAmount, LocalDate allocationDate, String allocationStatus, LocalDate distributedDate) {
        this.donationId = donationId;
        this.allocatedTo = allocatedTo;
        this.quantity = quantity;
        this.cashAmount = cashAmount;
        this.allocationDate = allocationDate;
        this.allocationStatus = allocationStatus;
        this.distributedDate = distributedDate;
    }

    public int getAllocationId() { return allocationId; }
    public void setAllocationId(int allocationId) { this.allocationId = allocationId; }

    public int getDonationId() { return donationId; }
    public void setDonationId(int donationId) { this.donationId = donationId; }

    public String getAllocatedTo() { return allocatedTo; }
    public void setAllocatedTo(String allocatedTo) { this.allocatedTo = allocatedTo; }

    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }

    public BigDecimal getCashAmount() { return cashAmount; }
    public void setCashAmount(BigDecimal cashAmount) { this.cashAmount = cashAmount; }

    public LocalDate getAllocationDate() { return allocationDate; }
    public void setAllocationDate(LocalDate allocationDate) { this.allocationDate = allocationDate; }

    public String getAllocationStatus() { return allocationStatus; }
    public void setAllocationStatus(String allocationStatus) { this.allocationStatus = allocationStatus; }

    public LocalDate getDistributedDate() { return distributedDate; }
    public void setDistributedDate(LocalDate distributedDate) { this.distributedDate = distributedDate; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}

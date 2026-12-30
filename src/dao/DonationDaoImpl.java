package dao;

import database.DatabaseConnection;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import model.DonationRecord;
import model.DonationAllocation;

/** All Donation SQL belongs in this DAO. */
public class DonationDaoImpl implements DonationDao {
    private final DatabaseConnection database;

    public DonationDaoImpl(DatabaseConnection database) {
        this.database = database;
    }

    private Connection connection() throws SQLException {
        Connection connection = database.openConnection();
        if (connection == null) {
            throw new SQLException("Cannot connect to resqdesk_db. Check MySQL and your password.");
        }
        return connection;
    }

    @Override
    public List<DonationRecord> getAll() throws SQLException {
        String sql = "SELECT donation_id, donor_name, donation_type, item_name, unit, quantity, cash_amount, donation_date, notes, created_at, donor_contact "
                + "FROM donations ORDER BY donation_date DESC, donation_id DESC";
        List<DonationRecord> rows = new ArrayList<>();
        try (Connection con = connection(); PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                DonationRecord d = new DonationRecord(rs.getString("donor_name"),
                        rs.getString("donation_type"), rs.getString("item_name"),
                        rs.getString("unit"), rs.getBigDecimal("quantity"),
                        rs.getBigDecimal("cash_amount"), rs.getObject("donation_date", LocalDate.class),
                        rs.getString("notes"));
                d.setDonationId(rs.getInt("donation_id"));
                d.setCreatedAt(rs.getObject("created_at", LocalDateTime.class));
                d.setDonorContact(rs.getString("donor_contact"));
                rows.add(d);
            }
        }
        return rows;
    }

    @Override
    public List<DonationAllocation> getAllocations() throws SQLException {
        String sql = "SELECT allocation_id, donation_id, allocated_to, quantity, cash_amount, allocation_date, allocation_status, distributed_date, created_at "
                + "FROM donation_allocations ORDER BY allocation_id";
        List<DonationAllocation> rows = new ArrayList<>();
        try (Connection con = connection(); PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                DonationAllocation a = new DonationAllocation(rs.getInt("donation_id"),
                        rs.getString("allocated_to"), rs.getBigDecimal("quantity"),
                        rs.getBigDecimal("cash_amount"), rs.getObject("allocation_date", LocalDate.class),
                        rs.getString("allocation_status"), rs.getObject("distributed_date", LocalDate.class));
                a.setAllocationId(rs.getInt("allocation_id"));
                a.setCreatedAt(rs.getObject("created_at", LocalDateTime.class));
                rows.add(a);
            }
        }
        return rows;
    }

    @Override
    public boolean save(DonationRecord donation, DonationAllocation allocation) throws SQLException {
        String sql = "INSERT INTO donations (donor_name, donation_type, item_name, unit, quantity, cash_amount, donation_date, notes, donor_contact) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = connection()) {
            con.setAutoCommit(false);
            try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, donation.getDonorName());
                ps.setString(2, donation.getDonationType());
                ps.setString(3, donation.getItemName());
                ps.setString(4, donation.getUnit());
                ps.setBigDecimal(5, donation.getQuantity());
                ps.setBigDecimal(6, donation.getCashAmount());
                ps.setObject(7, donation.getDonationDate());
                ps.setString(8, donation.getNotes());
                ps.setString(9, donation.getDonorContact());
                if (ps.executeUpdate() != 1) throw new SQLException("Donation was not inserted.");
                int id;
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) throw new SQLException("Donation ID was not returned.");
                    id = keys.getInt(1);
                }
                if (allocation != null) {
                    allocation.setDonationId(id);
                    validateAndInsertAllocation(con, allocation);
                }
                con.commit();
                donation.setDonationId(id);
                return true;
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }

    @Override
    public boolean allocate(DonationAllocation allocation) throws SQLException {
        try (Connection con = connection()) {
            con.setAutoCommit(false);
            try {
                validateAndInsertAllocation(con, allocation);
                con.commit();
                return true;
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }

    private void validateAndInsertAllocation(Connection con, DonationAllocation allocation) throws SQLException {
        // Lock the receipt before computing the remaining unallocated quantity or cash.
        // Concurrent saves cannot allocate the same resources twice through this DAO.
        String lock = "SELECT donation_type, quantity, cash_amount, donation_date FROM donations WHERE donation_id = ? FOR UPDATE";
        BigDecimal total;
        boolean cash;
        LocalDate donationDate;
        try (PreparedStatement ps = con.prepareStatement(lock)) {
            ps.setInt(1, allocation.getDonationId());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("Donation not found.");
                cash = "Cash".equals(rs.getString("donation_type"));
                total = rs.getBigDecimal(cash ? "cash_amount" : "quantity");
                donationDate = rs.getObject("donation_date", LocalDate.class);
            }
        }
        BigDecimal amount = cash ? allocation.getCashAmount() : allocation.getQuantity();
        BigDecimal wrongUnit = cash ? allocation.getQuantity() : allocation.getCashAmount();
        if (amount == null || amount.signum() <= 0 || wrongUnit != null
                || allocation.getAllocatedTo() == null || allocation.getAllocatedTo().isBlank()
                || allocation.getAllocationDate() == null || allocation.getAllocationDate().isBefore(donationDate)) {
            throw new SQLException("Allocation must match the donation type, have a positive amount, destination and valid date.");
        }
        BigDecimal already;
        String sum = cash
                ? "SELECT COALESCE(SUM(cash_amount), 0) FROM donation_allocations WHERE donation_id = ?"
                : "SELECT COALESCE(SUM(quantity), 0) FROM donation_allocations WHERE donation_id = ?";
        try (PreparedStatement ps = con.prepareStatement(sum)) {
            ps.setInt(1, allocation.getDonationId());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                already = rs.getBigDecimal(1);
            }
        }
        if (already.add(amount).compareTo(total) > 0) {
            throw new SQLException("Allocation exceeds the remaining available amount.");
        }
        String insert = "INSERT INTO donation_allocations (donation_id, allocated_to, quantity, cash_amount, allocation_date, allocation_status) VALUES (?, ?, ?, ?, ?, 'ALLOCATED')";
        try (PreparedStatement ps = con.prepareStatement(insert)) {
            ps.setInt(1, allocation.getDonationId());
            ps.setString(2, allocation.getAllocatedTo());
            ps.setBigDecimal(3, allocation.getQuantity());
            ps.setBigDecimal(4, allocation.getCashAmount());
            ps.setObject(5, allocation.getAllocationDate());
            if (ps.executeUpdate() != 1) throw new SQLException("Allocation was not inserted.");
        }
    }

    @Override
    public boolean markDistributed(int allocationId, LocalDate date) throws SQLException {
        String sql = "UPDATE donation_allocations SET allocation_status = 'DISTRIBUTED', distributed_date = ? "
                + "WHERE allocation_id = ? AND allocation_status = 'ALLOCATED' AND allocation_date <= ?";
        try (Connection con = connection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setObject(1, date);
            ps.setInt(2, allocationId);
            ps.setObject(3, date);
            return ps.executeUpdate() == 1;
        }
    }
}

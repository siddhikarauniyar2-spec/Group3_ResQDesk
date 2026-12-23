package dao;

import database.DatabaseConnection;
import model.Donation;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DonationDAO {
    private final DatabaseConnection databaseConnection;

    public DonationDAO(DatabaseConnection databaseConnection) {
        this.databaseConnection = databaseConnection;
    }

    public void addDonation(Donation donation) throws SQLException {
        String sql = "INSERT INTO donations "
                + "(donor_name, item_amount, donation_date, allocated_to, status) "
                + "VALUES (?, ?, ?, ?, ?)";

        try (Connection con = databaseConnection.openConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, donation.getDonorName());
            ps.setString(2, donation.getItemAmount());
            ps.setDate(3, Date.valueOf(donation.getDonationDate()));
            ps.setString(4, donation.getAllocatedTo());
            ps.setString(5, donation.getStatus());
            ps.executeUpdate();
        }
    }

    public List<Donation> getAllDonations() throws SQLException {
        return findDonations("", "ALL");
    }

    public List<Donation> findDonations(String keyword, String filter)
            throws SQLException {
        StringBuilder sql = new StringBuilder(
            "SELECT donation_id, donor_name, item_amount, donation_date, "
          + "allocated_to, status FROM donations WHERE "
          + "(donor_name LIKE ? OR item_amount LIKE ? "
          + "OR COALESCE(allocated_to, '') LIKE ?) ");

        if ("ALLOCATED".equals(filter)) {
            sql.append("AND status = 'ALLOCATED' ");
        } else if ("NOT ALLOCATED".equals(filter)) {
            sql.append("AND status = 'NOT ALLOCATED' ");
        }

        sql.append("ORDER BY donation_date DESC, donation_id DESC");

        List<Donation> donations = new ArrayList<Donation>();
        String search = "%" + (keyword == null ? "" : keyword.trim()) + "%";

        try (Connection con = databaseConnection.openConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {
            ps.setString(1, search);
            ps.setString(2, search);
            ps.setString(3, search);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Donation d = new Donation();
                    d.setDonationId(rs.getInt("donation_id"));
                    d.setDonorName(rs.getString("donor_name"));
                    d.setItemAmount(rs.getString("item_amount"));
                    d.setDonationDate(rs.getDate("donation_date").toLocalDate());
                    d.setAllocatedTo(rs.getString("allocated_to"));
                    d.setStatus(rs.getString("status"));
                    donations.add(d);
                }
            }
        }
        return donations;
    }

    public boolean updateAllocation(int donationId, String allocatedTo)
            throws SQLException {
        String area = (allocatedTo == null || allocatedTo.trim().isEmpty())
                ? null : allocatedTo.trim();
        String status = area == null ? "NOT ALLOCATED" : "ALLOCATED";

        String sql = "UPDATE donations SET allocated_to = ?, status = ? "
                   + "WHERE donation_id = ?";

        try (Connection con = databaseConnection.openConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, area);
            ps.setString(2, status);
            ps.setInt(3, donationId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean deleteDonation(int donationId) throws SQLException {
        String sql = "DELETE FROM donations WHERE donation_id = ?";
        try (Connection con = databaseConnection.openConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, donationId);
            return ps.executeUpdate() > 0;
        }
    }

    public Donation getDonationById(int donationId) throws SQLException {
        String sql = "SELECT donation_id, donor_name, item_amount, "
                   + "donation_date, allocated_to, status "
                   + "FROM donations WHERE donation_id = ?";

        try (Connection con = databaseConnection.openConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, donationId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;

                Donation d = new Donation();
                d.setDonationId(rs.getInt("donation_id"));
                d.setDonorName(rs.getString("donor_name"));
                d.setItemAmount(rs.getString("item_amount"));
                d.setDonationDate(rs.getDate("donation_date").toLocalDate());
                d.setAllocatedTo(rs.getString("allocated_to"));
                d.setStatus(rs.getString("status"));
                return d;
            }
        }
    }

    // These are counts of donation records, not sums of unlike units/currencies.
    public int countByStatus(String status) throws SQLException {
        String sql = "SELECT COUNT(*) FROM donations WHERE status = ?";
        try (Connection con = databaseConnection.openConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, status);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public int countAll() throws SQLException {
        String sql = "SELECT COUNT(*) FROM donations";
        try (Connection con = databaseConnection.openConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }
}

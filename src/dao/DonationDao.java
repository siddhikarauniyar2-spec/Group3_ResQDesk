package dao;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import model.DonationRecord;
import model.DonationAllocation;

public interface DonationDao {
    List<DonationRecord> getAll() throws SQLException;
    List<DonationAllocation> getAllocations() throws SQLException;
    boolean save(DonationRecord donation, DonationAllocation allocation) throws SQLException;
    boolean allocate(DonationAllocation allocation) throws SQLException;
    boolean markDistributed(int allocationId, LocalDate date) throws SQLException;
}

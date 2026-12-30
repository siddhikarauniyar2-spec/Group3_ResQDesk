package dao;

import database.DatabaseConnection;
import database.MySqlConnection;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import model.ReportRow;

public class ReportDaoImpl implements ReportDao {

    private final DatabaseConnection db =
            new MySqlConnection();

    @Override
    public List<ReportRow> getAidRequestReport(
            String fromDate, String toDate, int wardNo) {

        String sql =
                "SELECT request_type, "
                + "       COUNT(*) AS requests, "
                + "       SUM(CASE WHEN status = 'COMPLETED' THEN 1 ELSE 0 END) AS completed, "
                + "       SUM(CASE WHEN status = 'COMPLETED' THEN 0 ELSE 1 END) AS pending "
                + "FROM aid_requests "
                + "WHERE submitted_at >= ? "
                + "  AND submitted_at < DATE_ADD(?, INTERVAL 1 DAY) "
                + "  AND (? = 0 OR ward_no = ?) "
                + "GROUP BY request_type "
                + "ORDER BY request_type";

        return readRows(sql, fromDate, toDate, wardNo, wardNo);
    }

    @Override
    public List<ReportRow> getIncidentReport(
            String fromDate, String toDate, int wardNo) {

        String sql =
                "SELECT incident_type, "
                + "       COUNT(*) AS incidents, "
                + "       COALESCE(SUM(affected_families), 0) AS families, "
                + "       COALESCE(SUM(affected_people), 0) AS people "
                + "FROM incidents "
                + "WHERE incident_date BETWEEN ? AND ? "
                + "  AND (? = 0 OR ward = CONCAT('Ward ', ?)) "
                + "GROUP BY incident_type "
                + "ORDER BY incident_type";

        return readRows(sql, fromDate, toDate, wardNo, wardNo);
    }

    // Stock is what was donated minus what was already allocated.
    @Override
    public List<ReportRow> getInventoryReport(String toDate) {

        String sql =
                "SELECT CONCAT(MIN(d.item_name), ' (', MIN(d.unit), ')') AS item, "
                + "       SUM(d.quantity) AS received, "
                + "       SUM(COALESCE(a.quantity, 0)) AS allocated, "
                + "       SUM(d.quantity - COALESCE(a.quantity, 0)) AS available "
                + "FROM donations d "
                + "LEFT JOIN (SELECT donation_id, SUM(quantity) AS quantity "
                + "           FROM donation_allocations "
                + "           WHERE allocation_date <= ? "
                + "           GROUP BY donation_id) a ON a.donation_id = d.donation_id "
                + "WHERE d.donation_type = 'Goods' "
                + "  AND d.donation_date <= ? "
                + "GROUP BY LOWER(TRIM(d.item_name)), LOWER(TRIM(d.unit)) "
                + "ORDER BY item";

        return readRows(sql, toDate, toDate);
    }

    @Override
    public List<ReportRow> getAllocationReport(
            String fromDate, String toDate, int wardNo) {

        String sql =
                "SELECT CASE WHEN MIN(d.donation_type) = 'Cash' THEN 'Cash (Rs.)' "
                + "            ELSE CONCAT(MIN(d.item_name), ' (', MIN(d.unit), ')') END AS item, "
                + "       SUM(COALESCE(a.quantity, a.cash_amount)) AS allocated, "
                + "       SUM(CASE WHEN a.allocation_status = 'DISTRIBUTED' "
                + "                THEN COALESCE(a.quantity, a.cash_amount) ELSE 0 END) AS distributed, "
                + "       SUM(CASE WHEN a.allocation_status = 'DISTRIBUTED' "
                + "                THEN 0 ELSE COALESCE(a.quantity, a.cash_amount) END) AS not_distributed "
                + "FROM donation_allocations a "
                + "JOIN donations d ON d.donation_id = a.donation_id "
                + "WHERE a.allocation_date BETWEEN ? AND ? "
                + "  AND (? = 0 OR a.allocated_to = CONCAT('Ward ', ?)) "
                + "GROUP BY d.donation_type, LOWER(TRIM(d.item_name)), LOWER(TRIM(d.unit)) "
                + "ORDER BY item";

        return readRows(sql, fromDate, toDate, wardNo, wardNo);
    }

    @Override
    public List<ReportRow> getShelterReport(int wardNo) {

        String sql =
                "SELECT shelter_name, "
                + "       capacity, "
                + "       occupancy, "
                + "       GREATEST(capacity - occupancy, 0) AS free_spaces "
                + "FROM shelters "
                + "WHERE UPPER(status) <> 'INACTIVE' "
                + "  AND (? = 0 OR area = CONCAT('Ward ', ?)) "
                + "ORDER BY shelter_name";

        return readRows(sql, wardNo, wardNo);
    }

    @Override
    public List<ReportRow> getVolunteerReport(int wardNo) {

        String sql =
                "SELECT COALESCE(NULLIF(TRIM(location), ''), 'Not given') AS place, "
                + "       COUNT(*) AS volunteers "
                + "FROM volunteers "
                + "WHERE (? = 0 OR location = CONCAT('Ward ', ?)) "
                + "GROUP BY place "
                + "ORDER BY place";

        return readRows(sql, wardNo, wardNo);
    }

    @Override
    public List<ReportRow> getDonationReport(
            String fromDate, String toDate) {

        String sql =
                "SELECT CASE WHEN MIN(donation_type) = 'Cash' THEN 'Cash (Rs.)' "
                + "            ELSE CONCAT(MIN(item_name), ' (', MIN(unit), ')') END AS item, "
                + "       COUNT(*) AS donations, "
                + "       SUM(COALESCE(quantity, cash_amount)) AS total_received, "
                + "       MAX(donation_date) AS last_donation "
                + "FROM donations "
                + "WHERE donation_date BETWEEN ? AND ? "
                + "GROUP BY donation_type, LOWER(TRIM(item_name)), LOWER(TRIM(unit)) "
                + "ORDER BY item";

        return readRows(sql, fromDate, toDate);
    }

    @Override
    public List<ReportRow> getAidRequestDetails(
            String fromDate, String toDate, int wardNo) {

        String sql =
                "SELECT request_id, DATE(submitted_at), request_type, "
                + "       CONCAT('Ward ', ward_no), people_count, urgency, status "
                + "FROM aid_requests "
                + "WHERE submitted_at >= ? "
                + "  AND submitted_at < DATE_ADD(?, INTERVAL 1 DAY) "
                + "  AND (? = 0 OR ward_no = ?) "
                + "ORDER BY submitted_at, request_id";

        return readRows(sql, fromDate, toDate, wardNo, wardNo);
    }

    @Override
    public List<ReportRow> getIncidentDetails(
            String fromDate, String toDate, int wardNo) {

        String sql =
                "SELECT id, incident_date, incident_type, ward, "
                + "       affected_families, affected_people, severity "
                + "FROM incidents "
                + "WHERE incident_date BETWEEN ? AND ? "
                + "  AND (? = 0 OR ward = CONCAT('Ward ', ?)) "
                + "ORDER BY incident_date, id";

        return readRows(sql, fromDate, toDate, wardNo, wardNo);
    }

    @Override
    public List<ReportRow> getInventoryDetails(String toDate) {

        String sql =
                "SELECT d.donation_id, d.donation_date, d.donor_name, "
                + "       CONCAT(d.item_name, ' (', d.unit, ')') AS item, d.quantity, "
                + "       COALESCE(a.quantity, 0) AS allocated, "
                + "       d.quantity - COALESCE(a.quantity, 0) AS in_stock "
                + "FROM donations d "
                + "LEFT JOIN (SELECT donation_id, SUM(quantity) AS quantity "
                + "           FROM donation_allocations "
                + "           WHERE allocation_date <= ? "
                + "           GROUP BY donation_id) a ON a.donation_id = d.donation_id "
                + "WHERE d.donation_type = 'Goods' "
                + "  AND d.donation_date <= ? "
                + "ORDER BY d.donation_date, d.donation_id";

        return readRows(sql, toDate, toDate);
    }

    @Override
    public List<ReportRow> getAllocationDetails(
            String fromDate, String toDate, int wardNo) {

        String sql =
                "SELECT a.allocation_id, a.allocation_date, "
                + "       CASE WHEN d.donation_type = 'Cash' THEN 'Cash (Rs.)' "
                + "            ELSE CONCAT(d.item_name, ' (', d.unit, ')') END AS item, "
                + "       a.allocated_to, COALESCE(a.quantity, a.cash_amount) AS amount, "
                + "       a.allocation_status, a.distributed_date "
                + "FROM donation_allocations a "
                + "JOIN donations d ON d.donation_id = a.donation_id "
                + "WHERE a.allocation_date BETWEEN ? AND ? "
                + "  AND (? = 0 OR a.allocated_to = CONCAT('Ward ', ?)) "
                + "ORDER BY a.allocation_date, a.allocation_id";

        return readRows(sql, fromDate, toDate, wardNo, wardNo);
    }

    @Override
    public List<ReportRow> getShelterDetails(int wardNo) {

        String sql =
                "SELECT shelter_id, shelter_name, area, capacity, occupancy, "
                + "       GREATEST(capacity - occupancy, 0) AS free_spaces, status "
                + "FROM shelters "
                + "WHERE UPPER(status) <> 'INACTIVE' "
                + "  AND (? = 0 OR area = CONCAT('Ward ', ?)) "
                + "ORDER BY shelter_name";

        return readRows(sql, wardNo, wardNo);
    }

    @Override
    public List<ReportRow> getVolunteerDetails(int wardNo) {

        String sql =
                "SELECT volunteer_id, location "
                + "FROM volunteers "
                + "WHERE (? = 0 OR location = CONCAT('Ward ', ?)) "
                + "ORDER BY location, volunteer_id";

        return readRows(sql, wardNo, wardNo);
    }

    @Override
    public List<ReportRow> getDonationDetails(
            String fromDate, String toDate) {

        String sql =
                "SELECT d.donation_id, d.donation_date, d.donor_name, "
                + "       CASE WHEN d.donation_type = 'Cash' THEN 'Cash (Rs.)' "
                + "            ELSE CONCAT(d.item_name, ' (', d.unit, ')') END AS item, "
                + "       COALESCE(d.quantity, d.cash_amount) AS amount, d.notes "
                + "FROM donations d "
                + "WHERE d.donation_date BETWEEN ? AND ? "
                + "ORDER BY d.donation_date, d.donation_id";

        return readRows(sql, fromDate, toDate);
    }

    @Override
    public LocalDate[] getAidRequestDates(int wardNo) {
        return readDates(
                "SELECT MIN(DATE(submitted_at)), MAX(DATE(submitted_at)) "
                + "FROM aid_requests WHERE (? = 0 OR ward_no = ?)",
                wardNo, wardNo);
    }

    @Override
    public LocalDate[] getIncidentDates(int wardNo) {
        return readDates(
                "SELECT MIN(incident_date), MAX(incident_date) "
                + "FROM incidents WHERE (? = 0 OR ward = CONCAT('Ward ', ?))",
                wardNo, wardNo);
    }

    @Override
    public LocalDate[] getAllocationDates(int wardNo) {
        return readDates(
                "SELECT MIN(allocation_date), MAX(allocation_date) "
                + "FROM donation_allocations "
                + "WHERE (? = 0 OR allocated_to = CONCAT('Ward ', ?))",
                wardNo, wardNo);
    }

    @Override
    public LocalDate[] getDonationDates() {
        return readDates(
                "SELECT MIN(donation_date), MAX(donation_date) "
                + "FROM donations");
    }

    private LocalDate[] readDates(String sql, Object... values) {
        List<ReportRow> rows = readRows(sql, values);

        if (rows == null) {
            return null;
        }

        Object[] dates = rows.get(0).getValues();

        if (dates[0] == null) {
            return new LocalDate[0];
        }

        return new LocalDate[]{
            ((Date) dates[0]).toLocalDate(),
            ((Date) dates[1]).toLocalDate()
        };
    }

    // Runs one SELECT. The values fill the ? marks in order.
    private List<ReportRow> readRows(String sql, Object... values) {
        List<ReportRow> rows = new ArrayList<>();

        try (Connection conn = db.openConnection()) {

            if (conn == null) {
                return null;
            }

            try (PreparedStatement stmt = conn.prepareStatement(sql)) {

                for (int i = 0; i < values.length; i++) {
                    stmt.setObject(i + 1, values[i]);
                }

                try (ResultSet rs = stmt.executeQuery()) {
                    int columns = rs.getMetaData().getColumnCount();

                    while (rs.next()) {
                        Object[] row = new Object[columns];

                        for (int i = 0; i < columns; i++) {
                            row[i] = rs.getObject(i + 1);
                        }

                        rows.add(new ReportRow(row));
                    }
                }
            }

            return rows;

        } catch (Exception ex) {
            System.out.println(
                    "Report database error: " + ex.getMessage());
            ex.printStackTrace();
            return null;
        }
    }
}

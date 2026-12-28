package dao;

import database.DatabaseConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import model.DashboardSummary;
import model.ShelterOccupancy;
import model.UrgentRequest;

/**
 * All the SQL of the dashboard.
 *
 * @author Nirjala
 */
public class DashboardDaoImpl implements DashboardDao {

    private static final String COUNT_INCIDENTS_SQL
            = "SELECT COUNT(*) FROM incidents";

    private static final String COUNT_PENDING_SQL
            = "SELECT COUNT(*) FROM aid_requests WHERE status = ?";

    private static final String SPACE_LEFT_SQL
            = "SELECT COALESCE(SUM(GREATEST(capacity - occupancy, 0)), 0) "
            + "FROM shelters WHERE status <> ?";

    private static final String COUNT_VOLUNTEERS_SQL
            = "SELECT COUNT(*) FROM volunteers";

    private static final String DISTRIBUTED_SQL
            = "SELECT COALESCE(SUM(quantity), 0) "
            + "FROM donation_allocations WHERE allocation_status = ?";

    // aid_requests as it is used by the Aid Request and Report pages
    private static final String URGENT_SQL
            = "SELECT request_id, requester_name AS requester, "
            + "aid_type AS aid "
            + "FROM aid_requests WHERE priority = ? AND status = ? "
            + "ORDER BY request_id DESC";

    // aid_requests as it is used by the Citizen Home page
    private static final String URGENT_CITIZEN_SQL
            = "SELECT r.request_id, c.full_name AS requester, "
            + "r.request_type AS aid "
            + "FROM aid_requests r "
            + "INNER JOIN citizens c ON c.citizen_id = r.citizen_id "
            + "WHERE r.urgency = ? AND r.status = ? "
            + "ORDER BY r.request_id DESC";

    private static final String HAS_COLUMN_SQL
            = "SELECT COUNT(*) FROM information_schema.COLUMNS "
            + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?";

    private static final String SHELTERS_SQL
            = "SELECT shelter_name, occupancy, capacity "
            + "FROM shelters WHERE status <> ? "
            + "ORDER BY occupancy / NULLIF(capacity, 0) DESC, shelter_name";

    private final DatabaseConnection database;

    public DashboardDaoImpl(DatabaseConnection database) {
        this.database = database;
    }

    @Override
    public DashboardSummary getSummary() {
        try (Connection connection = database.openConnection()) {
            if (connection == null) {
                return null;
            }
            DashboardSummary summary = new DashboardSummary();
            summary.setActiveIncidents(readNumber(connection, COUNT_INCIDENTS_SQL));
            summary.setPendingRequests(readNumber(connection, COUNT_PENDING_SQL, "Pending"));
            summary.setShelterSpaceLeft(readNumber(connection, SPACE_LEFT_SQL, "Inactive"));
            summary.setVolunteers(readNumber(connection, COUNT_VOLUNTEERS_SQL));
            summary.setItemsDistributed(readNumber(connection, DISTRIBUTED_SQL, "DISTRIBUTED"));
            // Low stock stays -1: the Inventory page has no database table yet.
            return summary;
        } catch (SQLException e) {
            System.out.println("Dashboard numbers error: " + e.getMessage());
            return null;
        }
    }

    @Override
    public List<UrgentRequest> getUrgentRequests() {
        try (Connection connection = database.openConnection()) {
            if (connection == null) {
                return null;
            }
            String sql = hasColumn(connection, "aid_requests", "requester_name")
                    ? URGENT_SQL : URGENT_CITIZEN_SQL;
            List<UrgentRequest> requests = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, "Urgent");
                statement.setString(2, "Pending");
                try (ResultSet result = statement.executeQuery()) {
                    while (result.next()) {
                        requests.add(new UrgentRequest(
                                result.getInt("request_id"),
                                result.getString("requester"),
                                result.getString("aid"),
                                "Urgent"));
                    }
                }
            }
            return requests;
        } catch (SQLException e) {
            System.out.println("Urgent requests error: " + e.getMessage());
            return null;
        }
    }

    @Override
    public List<ShelterOccupancy> getShelterOccupancy() {
        try (Connection connection = database.openConnection()) {
            if (connection == null) {
                return null;
            }
            List<ShelterOccupancy> shelters = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement(SHELTERS_SQL)) {
                statement.setString(1, "Inactive");
                try (ResultSet result = statement.executeQuery()) {
                    while (result.next()) {
                        shelters.add(new ShelterOccupancy(
                                result.getString("shelter_name"),
                                result.getInt("occupancy"),
                                result.getInt("capacity")));
                    }
                }
            }
            return shelters;
        } catch (SQLException e) {
            System.out.println("Shelter occupancy error: " + e.getMessage());
            return null;
        }
    }

    /**
     * Reads one number. Returns -1 if its table is missing, so one missing
     * table does not stop the other cards.
     */
    private int readNumber(Connection connection, String sql, String... values) {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) {
                statement.setString(i + 1, values[i]);
            }
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getInt(1) : 0;
            }
        } catch (SQLException e) {
            System.out.println("Dashboard card error: " + e.getMessage());
            return -1;
        }
    }

    private boolean hasColumn(Connection connection, String table, String column)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(HAS_COLUMN_SQL)) {
            statement.setString(1, table);
            statement.setString(2, column);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() && result.getInt(1) > 0;
            }
        }
    }
}

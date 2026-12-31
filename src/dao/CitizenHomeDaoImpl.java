package dao;

import database.DatabaseConnection;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import model.*;

public class CitizenHomeDaoImpl implements CitizenHomeDao {
    private final DatabaseConnection database;

    public CitizenHomeDaoImpl(DatabaseConnection database) {
        this.database = database;
    }

    private Connection open() throws SQLException {
        Connection connection = database.openConnection();
        if (connection == null) throw new SQLException("Unable to connect to the database.");
        return connection;
    }

    private Citizen citizen(ResultSet rs) throws SQLException {
        return new Citizen(rs.getInt("citizen_id"), rs.getString("citizen_code"),
                rs.getString("full_name"), rs.getString("contact_number"),
                rs.getString("email"), rs.getObject("ward_no", Integer.class),
                rs.getBoolean("is_demo"));
    }

    @Override
    public Optional<Citizen> findDemoCitizen() throws SQLException {
        String sql = "SELECT * FROM citizens WHERE citizen_code = ? AND is_demo = TRUE";
        try (Connection con = open(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, "DEMO-CITIZEN");
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(citizen(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public Optional<Citizen> findCitizen(int citizenId) throws SQLException {
        String sql = "SELECT * FROM citizens WHERE citizen_id = ?";
        try (Connection con = open(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, citizenId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(citizen(rs)) : Optional.empty();
            }
        }
    }

    /** Each signed-in user has one citizen record. It is added at the first sign in. */
    @Override
    public int findOrAddCitizen(User user) throws SQLException {
        String code = "USER-" + user.getId();
        String find = "SELECT citizen_id FROM citizens WHERE citizen_code = ? AND is_demo = FALSE";
        String add = "INSERT INTO citizens (citizen_code, full_name, email) VALUES (?, ?, ?)";
        try (Connection con = open()) {
            try (PreparedStatement ps = con.prepareStatement(find)) {
                ps.setString(1, code);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) return rs.getInt("citizen_id");
                }
            }
            try (PreparedStatement ps = con.prepareStatement(add, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, code);
                ps.setString(2, user.getFullName());
                ps.setString(3, user.getEmail());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) return keys.getInt(1);
                }
            }
        }
        throw new SQLException("The citizen record was not saved.");
    }

    @Override
    public List<CitizenAidRequest> findRequests(int citizenId) throws SQLException {
        String sql = "SELECT * FROM aid_requests WHERE citizen_id = ? "
                + "ORDER BY submitted_at DESC, request_id DESC";
        List<CitizenAidRequest> requests = new ArrayList<>();
        try (Connection con = open(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, citizenId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    requests.add(new CitizenAidRequest(rs.getInt("request_id"),
                            rs.getInt("citizen_id"), rs.getString("request_type"),
                            rs.getInt("ward_no"), rs.getInt("people_count"),
                            rs.getString("description"), rs.getString("urgency"),
                            rs.getString("status"), rs.getObject("submitted_at", LocalDateTime.class)));
                }
            }
        }
        return requests;
    }

    /** The database sets the request ID, the PENDING status and the date. */
    @Override
    public boolean addRequest(CitizenAidRequest request) throws SQLException {
        String sql = "INSERT INTO aid_requests "
                + "(citizen_id, request_type, ward_no, people_count, description, urgency) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection con = open(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, request.citizenId());
            ps.setString(2, request.requestType());
            ps.setInt(3, request.wardNo());
            ps.setInt(4, request.peopleCount());
            ps.setString(5, request.description());
            ps.setString(6, request.urgency());
            return ps.executeUpdate() > 0;
        }
    }

    @Override
    public List<AidRequestHistory> findRequestHistory(int citizenId, int requestId) throws SQLException {
        String sql = "SELECT h.* FROM aid_request_status_history h "
                + "JOIN aid_requests r ON r.request_id = h.request_id "
                + "WHERE r.citizen_id = ? AND r.request_id = ? ORDER BY h.event_at, h.history_id";
        List<AidRequestHistory> history = new ArrayList<>();
        try (Connection con = open(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, citizenId);
            ps.setInt(2, requestId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) history.add(new AidRequestHistory(rs.getInt("history_id"),
                        rs.getInt("request_id"), rs.getString("event_type"), rs.getString("status"),
                        rs.getObject("event_at", LocalDateTime.class), rs.getString("remark")));
            }
        }
        return history;
    }

    private CitizenAlert alert(ResultSet rs) throws SQLException {
        return new CitizenAlert(rs.getInt("alert_id"), rs.getObject("citizen_id", Integer.class),
                rs.getObject("request_id", Integer.class), rs.getString("alert_type"),
                rs.getString("severity"), rs.getString("title"), rs.getString("message"),
                rs.getBoolean("is_demo"), rs.getObject("created_at", LocalDateTime.class),
                rs.getObject("ward_no", Integer.class), rs.getObject("expires_at", LocalDateTime.class));
    }

    private static final String ELIGIBLE_ALERT = "a.is_demo = ? AND "
            + "(a.citizen_id = ? OR (a.citizen_id IS NULL AND a.is_demo = FALSE)) "
            + "AND (a.ward_no IS NULL OR a.ward_no = ?) "
            + "AND (a.expires_at IS NULL OR a.expires_at > NOW())";

    private void bindAlertScope(PreparedStatement ps, int start, Citizen citizen) throws SQLException {
        ps.setBoolean(start, citizen.demo());
        ps.setInt(start + 1, citizen.citizenId());
        if (citizen.wardNo() == null) ps.setNull(start + 2, Types.TINYINT);
        else ps.setInt(start + 2, citizen.wardNo());
    }

    @Override
    public List<CitizenAlert> findAlerts(Citizen citizen) throws SQLException {
        String sql = "SELECT a.* FROM alerts a WHERE " + ELIGIBLE_ALERT
                + " ORDER BY FIELD(a.severity, 'CRITICAL', 'WARNING', 'INFO'), a.created_at DESC, a.alert_id";
        List<CitizenAlert> alerts = new ArrayList<>();
        try (Connection con = open(); PreparedStatement ps = con.prepareStatement(sql)) {
            bindAlertScope(ps, 1, citizen);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) alerts.add(alert(rs));
            }
        }
        return alerts;
    }

    /** Every new status of an own aid request becomes one alert, for example "completed". */
    private void addRequestAlerts(Connection con, Citizen citizen) throws SQLException {
        String title = "CONCAT('Aid request AR-', LPAD(r.request_id, "
                + "GREATEST(3, LENGTH(r.request_id)), '0'), ' ', CASE h.event_type "
                + "WHEN 'SUBMITTED' THEN 'was submitted' "
                + "ELSE CONCAT('is now ', LOWER(REPLACE(h.status, '_', ' '))) END)";
        String sql = "INSERT INTO alerts (citizen_id, request_id, alert_type, severity, "
                + "title, message, is_demo, created_at) "
                + "SELECT r.citizen_id, r.request_id, 'REQUEST', 'INFO', " + title + ", "
                + "LEFT(COALESCE(h.remark, CONCAT(r.request_type, ', Ward ', r.ward_no)), 500), "
                + "FALSE, h.event_at FROM aid_request_status_history h "
                + "JOIN aid_requests r ON r.request_id = h.request_id "
                + "WHERE r.citizen_id = ? "
                + "AND h.event_type IN ('SUBMITTED', 'STATUS_CHANGED') "
                + "AND NOT EXISTS (SELECT 1 FROM alerts a WHERE a.request_id = r.request_id "
                + "AND a.alert_type = 'REQUEST' AND a.created_at = h.event_at "
                + "AND a.title = " + title + ")";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, citizen.citizenId());
            ps.executeUpdate();
        }
    }

    private void syncNotifications(Connection con, Citizen citizen) throws SQLException {
        String sql = "INSERT INTO citizen_notifications (citizen_id, alert_id) "
                + "SELECT ?, a.alert_id FROM alerts a WHERE " + ELIGIBLE_ALERT
                + " ON DUPLICATE KEY UPDATE read_at = citizen_notifications.read_at";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, citizen.citizenId());
            bindAlertScope(ps, 2, citizen);
            ps.executeUpdate();
        }
    }

    @Override
    public List<CitizenNotification> findNotifications(Citizen citizen) throws SQLException {
        String sql = "SELECT a.*, n.citizen_id AS notification_citizen_id, "
                + "n.read_at, n.created_at AS notification_created_at "
                + "FROM citizen_notifications n JOIN alerts a ON n.alert_id = a.alert_id "
                + "WHERE n.citizen_id = ? AND " + ELIGIBLE_ALERT
                + " ORDER BY n.created_at DESC, n.alert_id DESC";
        List<CitizenNotification> notifications = new ArrayList<>();
        try (Connection con = open()) {
            if (!citizen.demo()) {
                addRequestAlerts(con, citizen);
            }
            syncNotifications(con, citizen);
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1, citizen.citizenId());
                bindAlertScope(ps, 2, citizen);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) notifications.add(new CitizenNotification(
                            rs.getInt("notification_citizen_id"), rs.getInt("alert_id"),
                            rs.getObject("read_at", LocalDateTime.class),
                            rs.getObject("notification_created_at", LocalDateTime.class), alert(rs)));
                }
            }
        }
        return notifications;
    }

    @Override
    public int markNotificationsRead(Citizen citizen) throws SQLException {
        String sql = "UPDATE citizen_notifications n JOIN alerts a ON n.alert_id = a.alert_id "
                + "SET n.read_at = CURRENT_TIMESTAMP WHERE n.citizen_id = ? AND n.read_at IS NULL AND "
                + ELIGIBLE_ALERT;
        try (Connection con = open(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, citizen.citizenId());
            bindAlertScope(ps, 2, citizen);
            return ps.executeUpdate();
        }
    }

    @Override
    public int markNotificationRead(Citizen citizen, int alertId) throws SQLException {
        String sql = "UPDATE citizen_notifications n JOIN alerts a ON n.alert_id = a.alert_id "
                + "SET n.read_at = CURRENT_TIMESTAMP WHERE n.citizen_id = ? AND n.alert_id = ? "
                + "AND n.read_at IS NULL AND " + ELIGIBLE_ALERT;
        try (Connection con = open(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, citizen.citizenId());
            ps.setInt(2, alertId);
            bindAlertScope(ps, 3, citizen);
            return ps.executeUpdate();
        }
    }

    @Override
    public List<EmergencyContact> findEmergencyContacts(Integer wardNo) throws SQLException {
        String sql = "SELECT * FROM emergency_contacts WHERE is_active = TRUE AND verified_at IS NOT NULL "
                + "AND (ward_no IS NULL OR ward_no = ?) ORDER BY COALESCE(display_order, 65535), category, service_name";
        List<EmergencyContact> contacts = new ArrayList<>();
        try (Connection con = open(); PreparedStatement ps = con.prepareStatement(sql)) {
            if (wardNo == null) ps.setNull(1, Types.TINYINT); else ps.setInt(1, wardNo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) contacts.add(new EmergencyContact(rs.getInt("contact_id"),
                        rs.getString("service_name"), rs.getString("category"),
                        rs.getString("phone_number"), rs.getObject("ward_no", Integer.class),
                        rs.getObject("verified_at", LocalDateTime.class), rs.getString("source_url"),
                        rs.getString("service_note"), rs.getObject("display_order", Integer.class)));
            }
        }
        return contacts;
    }
}

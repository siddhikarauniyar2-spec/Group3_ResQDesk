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

    @Override
    public List<AidRequest> findRequests(int citizenId) throws SQLException {
        String sql = "SELECT * FROM aid_requests WHERE citizen_id = ? "
                + "ORDER BY submitted_at DESC, request_id DESC";
        List<AidRequest> requests = new ArrayList<>();
        try (Connection con = open(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, citizenId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    requests.add(new AidRequest(rs.getInt("request_id"),
                            rs.getInt("citizen_id"), rs.getString("request_type"),
                            rs.getInt("ward_no"), rs.getInt("people_count"),
                            rs.getString("description"), rs.getString("urgency"),
                            rs.getString("status"), rs.getObject("submitted_at", LocalDateTime.class)));
                }
            }
        }
        return requests;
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

    @Override
    public int createRequest(int citizenId, String requestType, int wardNo, int peopleCount,
                             String description, String urgency) throws SQLException {
        String requestSql = "INSERT INTO aid_requests "
                + "(citizen_id, request_type, ward_no, people_count, description, urgency) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        String alertSql = "INSERT INTO alerts (citizen_id, request_id, alert_type, severity, "
                + "title, message, is_demo) VALUES (?, ?, 'REQUEST', 'INFO', ?, ?, ?)";
        try (Connection con = open()) {
            con.setAutoCommit(false);
            try {
                boolean demo;
                try (PreparedStatement ps = con.prepareStatement(
                        "SELECT is_demo FROM citizens WHERE citizen_id = ? FOR UPDATE")) {
                    ps.setInt(1, citizenId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new SQLException("Citizen profile was not found.");
                        demo = rs.getBoolean("is_demo");
                    }
                }

                int requestId;
                try (PreparedStatement ps = con.prepareStatement(requestSql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, citizenId);
                    ps.setString(2, requestType);
                    ps.setInt(3, wardNo);
                    ps.setInt(4, peopleCount);
                    ps.setString(5, description);
                    ps.setString(6, urgency);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("Request ID was not generated.");
                        requestId = keys.getInt(1);
                    }
                }

                int alertId;
                try (PreparedStatement ps = con.prepareStatement(alertSql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, citizenId);
                    ps.setInt(2, requestId);
                    ps.setString(3, (demo ? "Demo: " : "") + String.format("Request AR-%03d submitted", requestId));
                    ps.setString(4, demo ? "Classroom test request saved. No real emergency team was contacted."
                            : "Your aid request has been saved and is pending review.");
                    ps.setBoolean(5, demo);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("Notification ID was not generated.");
                        alertId = keys.getInt(1);
                    }
                }
                try (PreparedStatement ps = con.prepareStatement(
                        "INSERT INTO citizen_notifications (citizen_id, alert_id) VALUES (?, ?)")) {
                    ps.setInt(1, citizenId);
                    ps.setInt(2, alertId);
                    ps.executeUpdate();
                }
                con.commit();
                return requestId;
            } catch (SQLException | RuntimeException e) {
                try { con.rollback(); } catch (SQLException rollback) { e.addSuppressed(rollback); }
                throw e;
            }
        }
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

    @Override
    public void updateProfile(int citizenId, String fullName, String contactNumber,
                              String email, Integer wardNo) throws SQLException {
        String sql = "UPDATE citizens SET full_name = ?, contact_number = ?, email = ?, ward_no = ? "
                + "WHERE citizen_id = ?";
        try (Connection con = open(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, fullName);
            ps.setString(2, contactNumber);
            ps.setString(3, email);
            if (wardNo == null) ps.setNull(4, Types.TINYINT); else ps.setInt(4, wardNo);
            ps.setInt(5, citizenId);
            if (ps.executeUpdate() != 1) throw new SQLException("Citizen profile was not found.");
        }
    }
}

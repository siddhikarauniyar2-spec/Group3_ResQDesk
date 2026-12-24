
package dao;

import database.DatabaseConnection;
import database.MySqlConnection;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import model.Incident;

public class IncidentDaoImpl implements IncidentDao {

    private final DatabaseConnection database =
            new MySqlConnection();

    // Add a new incident
    @Override
    public boolean addIncident(Incident incident) {

        String sql = "INSERT INTO incidents "
                + "(incident_type, incident_date, ward, "
                + "affected_families, affected_people, severity) "
                + "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection connection = database.openConnection()) {

            if (connection == null) {
                return false;
            }

            try (PreparedStatement statement =
                    connection.prepareStatement(sql)) {

                statement.setString(
                        1, incident.getIncidentType()
                );

                statement.setDate(
                        2, Date.valueOf(incident.getIncidentDate())
                );

                statement.setString(
                        3, incident.getWard()
                );

                statement.setInt(
                        4, incident.getAffectedFamilies()
                );

                statement.setInt(
                        5, incident.getAffectedPeople()
                );

                statement.setString(
                        6, incident.getSeverity()
                );

                return statement.executeUpdate() > 0;
            }

        } catch (SQLException e) {

            e.printStackTrace();
            return false;
        }
    }

    // Get all incidents
    @Override
    public List<Incident> getAllIncidents() {

        return searchIncidents("", "All");
    }

    // Search incidents by ID, type, date, ward,
    // affected families, affected people or severity
    @Override
    public List<Incident> searchIncidents(
            String keyword, String severity) {

        List<Incident> incidents = new ArrayList<>();

        String sql = "SELECT * FROM incidents WHERE "
                + "(CONCAT('INC-', LPAD(id, 3, '0')) LIKE ? "
                + "OR CAST(id AS CHAR) LIKE ? "
                + "OR incident_type LIKE ? "
                + "OR CAST(incident_date AS CHAR) LIKE ? "
                + "OR ward LIKE ? "
                + "OR CAST(affected_families AS CHAR) LIKE ? "
                + "OR CAST(affected_people AS CHAR) LIKE ? "
                + "OR severity LIKE ?) "
                + "AND (? = 'All' OR severity = ?) "
                + "ORDER BY id DESC";

        String searchKeyword =
                keyword == null ? "" : keyword.trim();

        String filterSeverity =
                severity == null || severity.trim().isEmpty()
                        ? "All" : severity.trim();

        try (Connection connection = database.openConnection()) {

            if (connection == null) {
                return incidents;
            }

            try (PreparedStatement statement =
                    connection.prepareStatement(sql)) {

                String pattern = "%" + searchKeyword + "%";

                // Set search parameters
                for (int i = 1; i <= 8; i++) {
                    statement.setString(i, pattern);
                }

                // Set severity filter parameters
                statement.setString(9, filterSeverity);
                statement.setString(10, filterSeverity);

                try (ResultSet result = statement.executeQuery()) {

                    while (result.next()) {

                        Incident incident = new Incident();

                        incident.setId(
                                result.getInt("id")
                        );

                        incident.setIncidentType(
                                result.getString("incident_type")
                        );

                        Date sqlDate =
                                result.getDate("incident_date");

                        incident.setIncidentDate(
                                sqlDate == null
                                        ? null
                                        : sqlDate.toLocalDate()
                        );

                        incident.setWard(
                                result.getString("ward")
                        );

                        incident.setAffectedFamilies(
                                result.getInt("affected_families")
                        );

                        incident.setAffectedPeople(
                                result.getInt("affected_people")
                        );

                        incident.setSeverity(
                                result.getString("severity")
                        );

                        incidents.add(incident);
                    }
                }
            }

        } catch (SQLException e) {

            e.printStackTrace();
        }

        return incidents;
    }

    // Update incident severity
    @Override
    public boolean updateSeverity(int id, String severity) {

        String sql = "UPDATE incidents SET severity = ? WHERE id = ?";

        try (Connection connection = database.openConnection()) {

            if (connection == null) {
                return false;
            }

            try (PreparedStatement statement =
                    connection.prepareStatement(sql)) {

                statement.setString(1, severity);
                statement.setInt(2, id);

                return statement.executeUpdate() > 0;
            }

        } catch (SQLException e) {

            e.printStackTrace();
            return false;
        }
    }
}

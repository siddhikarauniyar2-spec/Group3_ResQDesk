package dao;

import database.DatabaseConnection;
import database.MySqlConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import model.Volunteer;

public class VolunteerDAO {

    private static final int MYSQL_DUPLICATE_ENTRY = 1062;

    private static final String INSERT_SQL
            = "INSERT INTO volunteers (user_id, phone, location) VALUES (?, ?, ?)";

    private static final String SELECT_BY_USER_ID_SQL
            = "SELECT volunteer_id, user_id, phone, location "
            + "FROM volunteers WHERE user_id = ?";

    private static final String SELECT_DETAILS_BY_USER_ID_SQL
            = "SELECT v.volunteer_id, v.user_id, u.name, u.email, v.phone, v.location "
            + "FROM volunteers v "
            + "INNER JOIN users u ON v.user_id = u.id "
            + "WHERE v.user_id = ?";

    private static final String SELECT_ALL_DETAILS_SQL
            = "SELECT v.volunteer_id, v.user_id, u.name, u.email, v.phone, v.location "
            + "FROM volunteers v "
            + "INNER JOIN users u ON v.user_id = u.id "
            + "ORDER BY v.volunteer_id";

    private static final String SELECT_USER_ACCOUNT_BY_ID_SQL
            = "SELECT id, name, email FROM users WHERE id = ?";

    private static final String UPDATE_SQL
            = "UPDATE volunteers SET phone = ?, location = ? WHERE user_id = ?";

    private static final String EXISTS_SQL
            = "SELECT 1 FROM volunteers WHERE user_id = ?";

    private final DatabaseConnection databaseConnection;

    public VolunteerDAO() {
        this(new MySqlConnection());
    }

    public VolunteerDAO(DatabaseConnection databaseConnection) {
        this.databaseConnection = databaseConnection;
    }

    public boolean insertVolunteer(Volunteer volunteer) throws SQLException {
        try (Connection connection = getConnection()) {

            if (profileExists(connection, volunteer.getUserId())) {
                return false;
            }

            try (PreparedStatement statement = connection.prepareStatement(
                    INSERT_SQL, Statement.RETURN_GENERATED_KEYS)) {

                statement.setInt(1, volunteer.getUserId());
                statement.setString(2, volunteer.getPhone());
                statement.setString(3, volunteer.getLocation());

                if (statement.executeUpdate() == 0) {
                    return false;
                }

                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (keys.next()) {
                        volunteer.setVolunteerId(keys.getInt(1));
                    }
                }
                return true;

            } catch (SQLException e) {
                if (e.getErrorCode() == MYSQL_DUPLICATE_ENTRY) {
                    return false;
                }
                throw e;
            }
        }
    }

    public Volunteer findVolunteerByUserId(int userId) throws SQLException {
        try (Connection connection = getConnection();
             PreparedStatement statement
                     = connection.prepareStatement(SELECT_BY_USER_ID_SQL)) {

            statement.setInt(1, userId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    Volunteer volunteer = new Volunteer();
                    volunteer.setVolunteerId(resultSet.getInt("volunteer_id"));
                    volunteer.setUserId(resultSet.getInt("user_id"));
                    volunteer.setPhone(resultSet.getString("phone"));
                    volunteer.setLocation(resultSet.getString("location"));
                    return volunteer;
                }
                return null;
            }
        }
    }

    public Volunteer findVolunteerDetailsByUserId(int userId) throws SQLException {
        try (Connection connection = getConnection();
             PreparedStatement statement
                     = connection.prepareStatement(SELECT_DETAILS_BY_USER_ID_SQL)) {

            statement.setInt(1, userId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    Volunteer volunteer = new Volunteer();
                    volunteer.setVolunteerId(resultSet.getInt("volunteer_id"));
                    volunteer.setUserId(resultSet.getInt("user_id"));
                    volunteer.setFullName(resultSet.getString("name"));
                    volunteer.setEmail(resultSet.getString("email"));
                    volunteer.setPhone(resultSet.getString("phone"));
                    volunteer.setLocation(resultSet.getString("location"));
                    return volunteer;
                }
                return null;
            }
        }
    }

    public List<Volunteer> findAllVolunteerDetails() throws SQLException {
        List<Volunteer> volunteers = new ArrayList<>();

        try (Connection connection = getConnection();
             PreparedStatement statement
                     = connection.prepareStatement(SELECT_ALL_DETAILS_SQL);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                Volunteer volunteer = new Volunteer();
                volunteer.setVolunteerId(resultSet.getInt("volunteer_id"));
                volunteer.setUserId(resultSet.getInt("user_id"));
                volunteer.setFullName(resultSet.getString("name"));
                volunteer.setEmail(resultSet.getString("email"));
                volunteer.setPhone(resultSet.getString("phone"));
                volunteer.setLocation(resultSet.getString("location"));
                volunteers.add(volunteer);
            }
        }

        return volunteers;
    }

    public Volunteer findUserAccountDetailsById(int userId) throws SQLException {
        try (Connection connection = getConnection();
             PreparedStatement statement
                     = connection.prepareStatement(SELECT_USER_ACCOUNT_BY_ID_SQL)) {

            statement.setInt(1, userId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    Volunteer volunteer = new Volunteer();
                    volunteer.setUserId(resultSet.getInt("id"));
                    volunteer.setFullName(resultSet.getString("name"));
                    volunteer.setEmail(resultSet.getString("email"));
                    return volunteer;
                }
                return null;
            }
        }
    }

    public boolean updateVolunteerContact(int userId, String phone, String location)
            throws SQLException {
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(UPDATE_SQL)) {

            statement.setString(1, phone);
            statement.setString(2, location);
            statement.setInt(3, userId);

            if (statement.executeUpdate() > 0) {
                return true;
            }

            return profileExists(connection, userId);
        }
    }

    public boolean volunteerProfileExists(int userId) throws SQLException {
        try (Connection connection = getConnection()) {
            return profileExists(connection, userId);
        }
    }

    private boolean profileExists(Connection connection, int userId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(EXISTS_SQL)) {
            statement.setInt(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    private Connection getConnection() throws SQLException {
        Connection connection = databaseConnection.openConnection();
        if (connection == null) {
            throw new SQLException("Could not open a database connection.");
        }
        return connection;
    }
}
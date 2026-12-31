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
import model.UserAccount;
import model.Volunteer;

public class VolunteerDaoImpl implements VolunteerDao {

    private static final int MYSQL_DUPLICATE_ENTRY = 1062;
    private static final int NOT_SAVED = 0;

    private static final String SELECT_ACCOUNT_BY_ID_SQL
            = "SELECT id, name, email, role FROM users WHERE id = ?";

    private static final String SELECT_ACCOUNT_BY_EMAIL_SQL
            = "SELECT id, name, email, role FROM users WHERE email = ?";

    private static final String SELECT_DETAILS_SQL
            = "SELECT v.volunteer_id, v.user_id, u.name, u.email, v.phone, v.location "
            + "FROM volunteers v "
            + "INNER JOIN users u ON v.user_id = u.id";

    private static final String SELECT_DETAILS_BY_USER_ID_SQL
            = SELECT_DETAILS_SQL + " WHERE v.user_id = ?";

    private static final String SELECT_ALL_DETAILS_SQL
            = SELECT_DETAILS_SQL
            + " WHERE LOWER(TRIM(u.role)) = LOWER(?) ORDER BY v.volunteer_id";

    private static final String SELECT_PROFILE_SQL
            = "SELECT volunteer_id FROM volunteers WHERE user_id = ?";

    // LOCK IN SHARE MODE: nobody can change the row until this transaction ends.
    private static final String LOCK_COORDINATOR_SQL
            = "SELECT id FROM users WHERE id = ? AND LOWER(TRIM(role)) = LOWER(?) "
            + "LOCK IN SHARE MODE";

    private static final String LOCK_VOLUNTEER_ACCOUNT_SQL
            = "SELECT id FROM users WHERE id = ? AND LOWER(TRIM(role)) = LOWER(?) "
            + "AND email = ? LOCK IN SHARE MODE";

    private static final String INSERT_PROFILE_SQL
            = "INSERT INTO volunteers (user_id, phone, location) VALUES (?, ?, ?)";

    private static final String UPDATE_CONTACT_SQL
            = "UPDATE volunteers SET phone = ?, location = ? WHERE user_id = ?";

    private final DatabaseConnection databaseConnection;

    public VolunteerDaoImpl() {
        this(new MySqlConnection());
    }

    public VolunteerDaoImpl(DatabaseConnection databaseConnection) {
        this.databaseConnection = databaseConnection;
    }

    @Override
    public UserAccount findAccountById(int userId) throws SQLException {
        try (Connection connection = getConnection();
             PreparedStatement statement
                     = connection.prepareStatement(SELECT_ACCOUNT_BY_ID_SQL)) {

            statement.setInt(1, userId);
            return readAccount(statement);
        }
    }

    @Override
    public UserAccount findAccountByEmail(String email) throws SQLException {
        try (Connection connection = getConnection();
             PreparedStatement statement
                     = connection.prepareStatement(SELECT_ACCOUNT_BY_EMAIL_SQL)) {

            statement.setString(1, email);
            return readAccount(statement);
        }
    }

    @Override
    public Volunteer findVolunteerDetailsByUserId(int userId) throws SQLException {
        try (Connection connection = getConnection();
             PreparedStatement statement
                     = connection.prepareStatement(SELECT_DETAILS_BY_USER_ID_SQL)) {

            statement.setInt(1, userId);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? readVolunteer(resultSet) : null;
            }
        }
    }

    @Override
    public List<Volunteer> findAllVolunteerDetails(String volunteerRole)
            throws SQLException {
        List<Volunteer> volunteers = new ArrayList<>();

        try (Connection connection = getConnection();
             PreparedStatement statement
                     = connection.prepareStatement(SELECT_ALL_DETAILS_SQL)) {

            statement.setString(1, volunteerRole);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    volunteers.add(readVolunteer(resultSet));
                }
            }
        }

        return volunteers;
    }

    @Override
    public boolean volunteerProfileExists(int userId) throws SQLException {
        try (Connection connection = getConnection()) {
            return profileExists(connection, userId);
        }
    }

    @Override
    public boolean registerVolunteer(int coordinatorUserId, String coordinatorRole,
                                     Volunteer volunteer, String volunteerRole)
            throws SQLException {
        try (Connection connection = getConnection()) {
            connection.setAutoCommit(false);

            try {
                int volunteerId = NOT_SAVED;

                if (lockCoordinator(connection, coordinatorUserId, coordinatorRole)
                        && lockVolunteerAccount(connection, volunteer, volunteerRole)
                        && !profileExists(connection, volunteer.getUserId())) {
                    volunteerId = insertProfile(connection, volunteer);
                }

                if (volunteerId == NOT_SAVED) {
                    connection.rollback();
                    return false;
                }

                connection.commit();
                volunteer.setVolunteerId(volunteerId);
                return true;

            } catch (SQLException | RuntimeException e) {
                rollback(connection, e);
                throw e;
            }
        }
    }

    @Override
    public boolean updateVolunteerContact(int userId, String phone, String location)
            throws SQLException {
        try (Connection connection = getConnection();
             PreparedStatement statement
                     = connection.prepareStatement(UPDATE_CONTACT_SQL)) {

            statement.setString(1, phone);
            statement.setString(2, location);
            statement.setInt(3, userId);

            if (statement.executeUpdate() > 0) {
                return true;
            }

            return profileExists(connection, userId);
        }
    }

    private boolean lockCoordinator(Connection connection, int userId, String role)
            throws SQLException {
        try (PreparedStatement statement
                     = connection.prepareStatement(LOCK_COORDINATOR_SQL)) {
            statement.setInt(1, userId);
            statement.setString(2, role);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    private boolean lockVolunteerAccount(Connection connection, Volunteer volunteer,
                                         String role) throws SQLException {
        try (PreparedStatement statement
                     = connection.prepareStatement(LOCK_VOLUNTEER_ACCOUNT_SQL)) {
            statement.setInt(1, volunteer.getUserId());
            statement.setString(2, role);
            statement.setString(3, volunteer.getEmail());

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    private int insertProfile(Connection connection, Volunteer volunteer)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                INSERT_PROFILE_SQL, Statement.RETURN_GENERATED_KEYS)) {

            statement.setInt(1, volunteer.getUserId());
            statement.setString(2, volunteer.getPhone());
            statement.setString(3, volunteer.getLocation());
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
            throw new SQLException("The new volunteer ID was not returned.");

        } catch (SQLException e) {
            if (e.getErrorCode() == MYSQL_DUPLICATE_ENTRY) {
                return NOT_SAVED;
            }
            throw e;
        }
    }

    private boolean profileExists(Connection connection, int userId) throws SQLException {
        try (PreparedStatement statement
                     = connection.prepareStatement(SELECT_PROFILE_SQL)) {
            statement.setInt(1, userId);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    private UserAccount readAccount(PreparedStatement statement) throws SQLException {
        try (ResultSet resultSet = statement.executeQuery()) {
            if (resultSet.next()) {
                return new UserAccount(
                        resultSet.getInt("id"),
                        resultSet.getString("name"),
                        resultSet.getString("email"),
                        resultSet.getString("role"));
            }
            return null;
        }
    }

    private Volunteer readVolunteer(ResultSet resultSet) throws SQLException {
        Volunteer volunteer = new Volunteer(
                resultSet.getInt("user_id"),
                resultSet.getString("name"),
                resultSet.getString("phone"),
                resultSet.getString("email"),
                resultSet.getString("location"));
        volunteer.setVolunteerId(resultSet.getInt("volunteer_id"));
        return volunteer;
    }

    private void rollback(Connection connection, Exception original) {
        try {
            connection.rollback();
        } catch (SQLException rollbackError) {
            original.addSuppressed(rollbackError);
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

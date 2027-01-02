package dao;

import database.DatabaseConnection;
import database.MySqlConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import model.RegistrationResult;
import model.RegistrationResult.Detail;
import model.RegistrationResult.Outcome;
import model.UserAccount;
import model.Volunteer;

public class VolunteerDaoImpl implements VolunteerDao {

    private static final String SELECT_ACCOUNT_SQL = "SELECT id, name, email, role FROM users ";

    private static final String SELECT_ACCOUNT_BY_ID_SQL = SELECT_ACCOUNT_SQL + "WHERE id = ?";

    private static final String SELECT_ACCOUNT_BY_EMAIL_SQL
            = SELECT_ACCOUNT_SQL + "WHERE email = ?";

    private static final String SELECT_ACCOUNTS_BY_ROLE_SQL
            = SELECT_ACCOUNT_SQL + "WHERE LOWER(TRIM(role)) = LOWER(?) ORDER BY id";

    // MySQL also ignores accents here, so the result can contain a few names too many.
    private static final String SELECT_ACCOUNTS_BY_NAME_SQL
            = SELECT_ACCOUNT_SQL + "WHERE LOWER(TRIM(role)) = LOWER(?) "
            + "AND TRIM(REGEXP_REPLACE(name, '[[:space:]]+', ' ')) = ? ORDER BY id";

    private static final String SELECT_VOLUNTEER_SQL
            = "SELECT v.volunteer_id, u.id AS user_id, u.name, u.email, v.phone, v.location, "
            + "v.registration_status, v.approved_by, v.approved_at ";

    private static final String SELECT_DETAILS_SQL
            = SELECT_VOLUNTEER_SQL + "FROM volunteers v INNER JOIN users u ON v.user_id = u.id ";

    private static final String SELECT_DETAILS_BY_USER_ID_SQL
            = SELECT_DETAILS_SQL + "WHERE v.user_id = ?";

    private static final String SELECT_ALL_DETAILS_SQL
            = SELECT_DETAILS_SQL
            + "WHERE LOWER(TRIM(u.role)) = LOWER(?) ORDER BY v.volunteer_id";

    // LEFT JOIN: an account without a profile is found too. Its columns from v are null.
    private static final String SELECT_ACCOUNTS_WITH_PROFILE_SQL
            = SELECT_VOLUNTEER_SQL + "FROM users u LEFT JOIN volunteers v ON v.user_id = u.id ";

    private static final String SELECT_ALL_ACCOUNTS_SQL
            = SELECT_ACCOUNTS_WITH_PROFILE_SQL
            + "WHERE LOWER(TRIM(u.role)) = LOWER(?) "
            + "ORDER BY v.volunteer_id IS NULL, v.volunteer_id, u.id";

    private static final String SELECT_PROFILE_SQL
            = "SELECT volunteer_id FROM volunteers WHERE user_id = ?";

    // LOCK IN SHARE MODE: nobody can change the row until this transaction ends.
    private static final String LOCK_COORDINATOR_SQL
            = "SELECT id FROM users WHERE id = ? AND LOWER(TRIM(role)) = LOWER(?) "
            + "LOCK IN SHARE MODE";

    // FOR UPDATE: locks the account row first and then the profile row. The other DAOs lock
    // them in the same order, so two transactions cannot block each other for ever.
    private static final String LOCK_VOLUNTEER_SQL
            = SELECT_ACCOUNTS_WITH_PROFILE_SQL
            + "WHERE u.id = ? AND LOWER(TRIM(u.role)) = LOWER(?) FOR UPDATE";

    private static final String APPROVE_SQL
            = "UPDATE volunteers SET registration_status = ?, approved_by = ?, "
            + "approved_at = CURRENT_TIMESTAMP "
            + "WHERE volunteer_id = ? AND registration_status = ?";

    private static final String INSERT_PROFILE_SQL
            = "INSERT INTO volunteers (user_id, phone, location, registration_status) "
            + "VALUES (?, ?, ?, ?)";

    private static final String UPDATE_CONTACT_SQL
            = "UPDATE volunteers SET phone = ?, location = ? WHERE volunteer_id = ?";

    private final DatabaseConnection databaseConnection;

    public VolunteerDaoImpl() {
        this(new MySqlConnection());
    }

    public VolunteerDaoImpl(DatabaseConnection databaseConnection) {
        this.databaseConnection = databaseConnection;
    }

    @Override
    public UserAccount findAccountById(int userId) throws SQLException {
        try (Connection connection = getConnection()) {
            return findAccountById(connection, userId);
        }
    }

    @Override
    public UserAccount findAccountByEmail(String email) throws SQLException {
        try (Connection connection = getConnection();
             PreparedStatement statement
                     = connection.prepareStatement(SELECT_ACCOUNT_BY_EMAIL_SQL)) {

            statement.setString(1, email);
            return readFirst(readAccounts(statement));
        }
    }

    @Override
    public List<UserAccount> findAccountsByFullName(String fullName, String role)
            throws SQLException {
        List<UserAccount> matches = new ArrayList<>();

        try (Connection connection = getConnection();
             PreparedStatement statement
                     = connection.prepareStatement(SELECT_ACCOUNTS_BY_NAME_SQL)) {

            statement.setString(1, role);
            statement.setString(2, toTextKey(fullName));
            for (UserAccount account : readAccounts(statement)) {
                if (toTextKey(account.getFullName()).equals(toTextKey(fullName))) {
                    matches.add(account);
                }
            }
        }

        return matches;
    }

    @Override
    public List<UserAccount> findAccountsByRole(String role) throws SQLException {
        try (Connection connection = getConnection();
             PreparedStatement statement
                     = connection.prepareStatement(SELECT_ACCOUNTS_BY_ROLE_SQL)) {

            statement.setString(1, role);
            return readAccounts(statement);
        }
    }

    @Override
    public List<Volunteer> findAllVolunteerAccounts(String volunteerRole)
            throws SQLException {
        return findVolunteers(SELECT_ALL_ACCOUNTS_SQL, volunteerRole);
    }

    @Override
    public Volunteer findVolunteerDetailsByUserId(int userId) throws SQLException {
        return readFirst(findVolunteers(SELECT_DETAILS_BY_USER_ID_SQL, userId));
    }

    @Override
    public List<Volunteer> findAllVolunteerDetails(String volunteerRole)
            throws SQLException {
        return findVolunteers(SELECT_ALL_DETAILS_SQL, volunteerRole);
    }

    @Override
    public boolean volunteerProfileExists(int userId) throws SQLException {
        try (Connection connection = getConnection();
             PreparedStatement statement
                     = connection.prepareStatement(SELECT_PROFILE_SQL)) {

            statement.setInt(1, userId);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    @Override
    public RegistrationResult approveVolunteer(int coordinatorUserId, String coordinatorRole,
                                               Volunteer entered, String volunteerRole)
            throws SQLException {
        try (Connection connection = getConnection()) {
            beginTransaction(connection);

            try {
                RegistrationResult result
                        = lockCoordinator(connection, coordinatorUserId, coordinatorRole)
                        ? checkAndApprove(connection, coordinatorUserId, entered, volunteerRole)
                        : new RegistrationResult(Outcome.NOT_A_COORDINATOR, null);
                connection.commit();
                return result;

            } catch (SQLException | RuntimeException e) {
                rollback(connection, e);
                throw e;
            }
        }
    }

    @Override
    public ContactSaveResult saveContactProfile(int userId, String volunteerRole,
                                                String phone, String location)
            throws SQLException {
        if (!ContactPolicy.isComplete(phone, location)) {
            throw new IllegalArgumentException("The phone number or the location is not valid.");
        }

        try (Connection connection = getConnection()) {
            beginTransaction(connection);

            try {
                Volunteer saved = lockVolunteer(connection, userId, volunteerRole);
                if (saved != null) {
                    writeContact(connection, saved, phone, location);
                }
                connection.commit();

                if (saved == null) {
                    return ContactSaveResult.REFUSED;
                }
                return isComplete(saved) || isApproved(saved)
                        ? ContactSaveResult.UPDATED : ContactSaveResult.FIRST_COMPLETED;

            } catch (SQLException | RuntimeException e) {
                rollback(connection, e);
                throw e;
            }
        }
    }

    /**
     * READ COMMITTED: after waiting for a lock, this transaction sees everything that the
     * transaction before it saved.
     */
    private void beginTransaction(Connection connection) throws SQLException {
        connection.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
        connection.setAutoCommit(false);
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

    /** From here on, nobody else can change this account or its profile. */
    private Volunteer lockVolunteer(Connection connection, int userId, String role)
            throws SQLException {
        try (PreparedStatement statement
                     = connection.prepareStatement(LOCK_VOLUNTEER_SQL)) {
            statement.setInt(1, userId);
            statement.setString(2, role);
            return readFirst(readVolunteers(statement));
        }
    }

    private RegistrationResult checkAndApprove(Connection connection, int coordinatorUserId,
                                               Volunteer entered, String volunteerRole)
            throws SQLException {
        Volunteer saved = lockVolunteer(connection, entered.getUserId(), volunteerRole);

        if (saved == null) {
            return new RegistrationResult(
                    findAccountById(connection, entered.getUserId()) == null
                    ? Outcome.ACCOUNT_NOT_FOUND : Outcome.NOT_A_VOLUNTEER, null);
        }
        if (!isComplete(saved)) {
            return new RegistrationResult(Outcome.PROFILE_INCOMPLETE, saved);
        }
        if (!REGISTRATION_PENDING.equals(saved.getRegistrationStatus())) {
            return new RegistrationResult(Outcome.ALREADY_APPROVED, saved);
        }

        List<Detail> mismatches = findMismatches(entered, saved);
        if (!mismatches.isEmpty()) {
            RegistrationResult result
                    = new RegistrationResult(Outcome.DETAILS_MISMATCH, saved);
            result.setMismatches(mismatches);
            return result;
        }

        writeApproval(connection, saved.getVolunteerId(), coordinatorUserId);
        // Read again, because MySQL has just set approved_at.
        return new RegistrationResult(Outcome.APPROVED,
                lockVolunteer(connection, entered.getUserId(), volunteerRole));
    }

    private void writeApproval(Connection connection, int volunteerId, int coordinatorUserId)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(APPROVE_SQL)) {
            statement.setString(1, REGISTRATION_APPROVED);
            statement.setInt(2, coordinatorUserId);
            statement.setInt(3, volunteerId);
            statement.setString(4, REGISTRATION_PENDING);

            if (statement.executeUpdate() != 1) {
                throw new SQLException("The pending profile was not found.");
            }
        }
    }

    /** Creates the profile, or changes only phone and location when there is one. */
    private void writeContact(Connection connection, Volunteer saved, String phone,
                              String location) throws SQLException {
        boolean newProfile = saved.getVolunteerId() == 0;

        try (PreparedStatement statement = connection.prepareStatement(
                newProfile ? INSERT_PROFILE_SQL : UPDATE_CONTACT_SQL)) {

            if (newProfile) {
                statement.setInt(1, saved.getUserId());
                statement.setString(2, phone);
                statement.setString(3, location);
                statement.setString(4, REGISTRATION_PENDING);
            } else {
                statement.setString(1, phone);
                statement.setString(2, location);
                statement.setInt(3, saved.getVolunteerId());
            }
            statement.executeUpdate();
        }
    }

    private static List<Detail> findMismatches(Volunteer entered, Volunteer saved) {
        List<Detail> mismatches = new ArrayList<>();
        if (!toTextKey(entered.getFullName()).equals(toTextKey(saved.getFullName()))) {
            mismatches.add(Detail.FULL_NAME);
        }
        if (!ContactPolicy.toPhoneKey(entered.getPhone())
                .equals(ContactPolicy.toPhoneKey(saved.getPhone()))) {
            mismatches.add(Detail.PHONE_NUMBER);
        }
        if (!toTextKey(entered.getEmail()).equals(toTextKey(saved.getEmail()))) {
            mismatches.add(Detail.EMAIL_ADDRESS);
        }
        if (!toTextKey(entered.getLocation()).equals(toTextKey(saved.getLocation()))) {
            mismatches.add(Detail.LOCATION);
        }
        return mismatches;
    }

    /** Letter case, outer spaces and repeated spaces do not matter in a comparison. */
    private static String toTextKey(String text) {
        return text == null
                ? "" : text.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    private static boolean isComplete(Volunteer volunteer) {
        return volunteer.getVolunteerId() > 0
                && ContactPolicy.isComplete(volunteer.getPhone(), volunteer.getLocation());
    }

    private static boolean isApproved(Volunteer volunteer) {
        return REGISTRATION_APPROVED.equals(volunteer.getRegistrationStatus());
    }

    private UserAccount findAccountById(Connection connection, int userId)
            throws SQLException {
        try (PreparedStatement statement
                     = connection.prepareStatement(SELECT_ACCOUNT_BY_ID_SQL)) {
            statement.setInt(1, userId);
            return readFirst(readAccounts(statement));
        }
    }

    private List<Volunteer> findVolunteers(String sql, Object value) throws SQLException {
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setObject(1, value);
            return readVolunteers(statement);
        }
    }

    private static <T> T readFirst(List<T> rows) {
        return rows.isEmpty() ? null : rows.get(0);
    }

    private List<UserAccount> readAccounts(PreparedStatement statement) throws SQLException {
        List<UserAccount> accounts = new ArrayList<>();
        try (ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                accounts.add(new UserAccount(
                        resultSet.getInt("id"),
                        resultSet.getString("name"),
                        resultSet.getString("email"),
                        resultSet.getString("role")));
            }
        }
        return accounts;
    }

    private List<Volunteer> readVolunteers(PreparedStatement statement) throws SQLException {
        List<Volunteer> volunteers = new ArrayList<>();
        try (ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                Volunteer volunteer = new Volunteer(
                        resultSet.getInt("user_id"),
                        resultSet.getString("name"),
                        resultSet.getString("phone"),
                        resultSet.getString("email"),
                        resultSet.getString("location"));
                // getInt() returns 0 for null, so an account without a profile gets 0.
                volunteer.setVolunteerId(resultSet.getInt("volunteer_id"));
                volunteer.setRegistrationStatus(resultSet.getString("registration_status"));
                volunteer.setApprovedBy(resultSet.getObject("approved_by", Integer.class));
                volunteer.setApprovedAt(
                        resultSet.getObject("approved_at", LocalDateTime.class));
                volunteers.add(volunteer);
            }
        }
        return volunteers;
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

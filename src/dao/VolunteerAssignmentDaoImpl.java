package dao;

import database.DatabaseConnection;
import database.MySqlConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import model.UserAccount;
import model.VolunteerAssignment;

public class VolunteerAssignmentDaoImpl implements VolunteerAssignmentDao {

    // LOCK IN SHARE MODE: nobody can change the row until this transaction ends.
    private static final String LOCK_COORDINATOR_SQL
            = "SELECT id FROM users WHERE id = ? AND LOWER(TRIM(role)) = LOWER(?) "
            + "LOCK IN SHARE MODE";

    private static final String SELECT_USER_ID_SQL
            = "SELECT user_id FROM volunteers WHERE volunteer_id = ?";

    // Saving the contact details or the availability, approving, assigning a task and
    // changing a status lock the same two rows in the same order. For one volunteer they run
    // one after the other and cannot block each other for ever. Only an approved volunteer is
    // found here. ContactPolicy then checks the phone and the location of the locked row.
    private static final String LOCK_APPROVED_PROFILE_SQL
            = "SELECT v.volunteer_id, v.phone, v.location FROM users u "
            + "INNER JOIN volunteers v ON v.user_id = u.id "
            + "WHERE u.id = ? AND LOWER(TRIM(u.role)) = LOWER(?) "
            + "AND v.registration_status = ? FOR UPDATE";

    // day_id 1 is Monday and 7 is Sunday, the same numbers as java.time.DayOfWeek.
    private static final String SELECT_AVAILABILITY_SQL
            = "SELECT d.day_id FROM volunteer_available_days d "
            + "INNER JOIN volunteer_available_times t ON t.volunteer_id = d.volunteer_id "
            + "WHERE d.volunteer_id = ? AND d.day_id = ? AND t.time_id = ?";

    private static final String SELECT_CONFLICT_SQL
            = "SELECT assignment_id FROM volunteer_assignments "
            + "WHERE volunteer_id = ? AND task_date = ? AND time_id = ? "
            + "AND status IN (?, ?) LIMIT 1";

    // status and created_at get their default values from the table.
    private static final String INSERT_ASSIGNMENT_SQL
            = "INSERT INTO volunteer_assignments (volunteer_id, assigned_by, task_name, "
            + "description, location, task_date, time_id) VALUES (?, ?, ?, ?, ?, ?, ?)";

    private static final String START_SQL
            = "UPDATE volunteer_assignments "
            + "SET status = ?, started_at = CURRENT_TIMESTAMP "
            + "WHERE assignment_id = ? AND volunteer_id = ? AND status = ?";

    private static final String COMPLETE_SQL
            = "UPDATE volunteer_assignments "
            + "SET status = ?, completed_at = CURRENT_TIMESTAMP "
            + "WHERE assignment_id = ? AND volunteer_id = ? AND status = ?";

    private static final String SELECT_ASSIGNMENTS_SQL
            = "SELECT a.assignment_id, a.volunteer_id, a.assigned_by, a.task_name, "
            + "a.description, a.location, a.task_date, a.time_id, t.time_name, a.status, "
            + "a.created_at, a.started_at, a.completed_at "
            + "FROM volunteer_assignments a "
            + "INNER JOIN availability_times t ON a.time_id = t.time_id "
            + "INNER JOIN volunteers v ON a.volunteer_id = v.volunteer_id "
            + "INNER JOIN users u ON v.user_id = u.id ";

    private static final String ORDER_BY_TASK_DATE
            = " ORDER BY a.task_date, a.time_id, a.assignment_id";

    private static final String SELECT_BY_ID_SQL
            = SELECT_ASSIGNMENTS_SQL + "WHERE a.assignment_id = ?";

    private static final String SELECT_ASSIGNED_ACCOUNT_SQL
            = "SELECT u.id, u.name, u.email, u.role FROM volunteer_assignments a "
            + "INNER JOIN volunteers v ON a.volunteer_id = v.volunteer_id "
            + "INNER JOIN users u ON v.user_id = u.id WHERE a.assignment_id = ?";

    private static final String SELECT_BY_VOLUNTEER_SQL
            = SELECT_ASSIGNMENTS_SQL + "WHERE a.volunteer_id = ?" + ORDER_BY_TASK_DATE;

    private static final String SELECT_CURRENT_SQL
            = SELECT_ASSIGNMENTS_SQL
            + "WHERE LOWER(TRIM(u.role)) = LOWER(?) AND (a.status IN (?, ?) "
            + "OR (a.status = ? AND DATE(a.completed_at) = CURRENT_DATE))"
            + ORDER_BY_TASK_DATE;

    private static final String OWN_ASSIGNMENTS
            = "WHERE u.id = ? AND LOWER(TRIM(u.role)) = LOWER(?)";

    private static final String SELECT_OWN_SQL
            = SELECT_ASSIGNMENTS_SQL + OWN_ASSIGNMENTS + ORDER_BY_TASK_DATE;

    private static final String SELECT_OWN_BY_DATE_SQL
            = SELECT_ASSIGNMENTS_SQL + OWN_ASSIGNMENTS
            + " AND a.task_date = ? AND a.status <> ?" + ORDER_BY_TASK_DATE;

    private static final String SELECT_OWN_ACTIVE_SQL
            = SELECT_ASSIGNMENTS_SQL + OWN_ASSIGNMENTS
            + " AND a.status IN (?, ?)" + ORDER_BY_TASK_DATE;

    private static final String SELECT_OWN_COMPLETED_SQL
            = SELECT_ASSIGNMENTS_SQL + OWN_ASSIGNMENTS
            + " AND a.status = ? ORDER BY a.completed_at DESC, a.assignment_id DESC";

    private static final String COUNT_OWN_SQL
            = "SELECT COUNT(*) FROM volunteer_assignments a "
            + "INNER JOIN volunteers v ON a.volunteer_id = v.volunteer_id "
            + "INNER JOIN users u ON v.user_id = u.id " + OWN_ASSIGNMENTS;

    private static final String COUNT_OWN_ACTIVE_SQL
            = COUNT_OWN_SQL + " AND a.status IN (?, ?)";

    private static final String COUNT_OWN_COMPLETED_SQL
            = COUNT_OWN_SQL + " AND a.status = ?";

    private final DatabaseConnection databaseConnection;

    public VolunteerAssignmentDaoImpl() {
        this(new MySqlConnection());
    }

    public VolunteerAssignmentDaoImpl(DatabaseConnection databaseConnection) {
        this.databaseConnection = databaseConnection;
    }

    @Override
    public boolean createAssignment(VolunteerAssignment assignment, String coordinatorRole,
                                    String volunteerRole) throws SQLException {
        if (assignment.getTaskDate().isBefore(LocalDate.now())) {
            return false;
        }

        try (Connection connection = getConnection()) {
            // READ COMMITTED: after waiting for a lock, this transaction sees everything
            // that the transaction before it saved.
            connection.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            connection.setAutoCommit(false);

            try {
                if (!lockCoordinator(connection, assignment.getAssignedBy(), coordinatorRole)
                        || !lockVolunteer(connection, assignment.getVolunteerId(),
                                volunteerRole)
                        || !isAvailable(connection, assignment)
                        || hasConflict(connection, assignment.getVolunteerId(),
                                assignment.getTaskDate(), assignment.getTimeId())) {
                    connection.rollback();
                    return false;
                }

                int assignmentId = insertAssignment(connection, assignment);
                connection.commit();
                assignment.setAssignmentId(assignmentId);
                return true;

            } catch (SQLException | RuntimeException e) {
                rollback(connection, e);
                throw e;
            }
        }
    }

    @Override
    public boolean hasConflict(int volunteerId, LocalDate taskDate, int timeId)
            throws SQLException {
        try (Connection connection = getConnection()) {
            return hasConflict(connection, volunteerId, taskDate, timeId);
        }
    }

    @Override
    public List<VolunteerAssignment> findByVolunteerId(int volunteerId) throws SQLException {
        return findAssignments(SELECT_BY_VOLUNTEER_SQL, volunteerId);
    }

    @Override
    public List<VolunteerAssignment> findCurrentForAllVolunteers(String volunteerRole)
            throws SQLException {
        return findAssignments(SELECT_CURRENT_SQL, volunteerRole,
                STATUS_ASSIGNED, STATUS_IN_PROGRESS, STATUS_COMPLETED);
    }

    @Override
    public VolunteerAssignment findById(int assignmentId) throws SQLException {
        List<VolunteerAssignment> assignments
                = findAssignments(SELECT_BY_ID_SQL, assignmentId);
        return assignments.isEmpty() ? null : assignments.get(0);
    }

    @Override
    public UserAccount findAssignedVolunteer(int assignmentId) throws SQLException {
        try (Connection connection = getConnection();
             PreparedStatement statement
                     = connection.prepareStatement(SELECT_ASSIGNED_ACCOUNT_SQL)) {

            statement.setInt(1, assignmentId);

            try (ResultSet resultSet = statement.executeQuery()) {
                return !resultSet.next() ? null : new UserAccount(
                        resultSet.getInt("id"),
                        resultSet.getString("name"),
                        resultSet.getString("email"),
                        resultSet.getString("role"));
            }
        }
    }

    @Override
    public List<VolunteerAssignment> findByUserId(int userId, String volunteerRole)
            throws SQLException {
        return findAssignments(SELECT_OWN_SQL, userId, volunteerRole);
    }

    @Override
    public List<VolunteerAssignment> findByUserIdAndDate(int userId, String volunteerRole,
            LocalDate taskDate) throws SQLException {
        return findAssignments(SELECT_OWN_BY_DATE_SQL, userId, volunteerRole,
                taskDate, STATUS_CANCELLED);
    }

    @Override
    public List<VolunteerAssignment> findActiveByUserId(int userId, String volunteerRole)
            throws SQLException {
        return findAssignments(SELECT_OWN_ACTIVE_SQL, userId, volunteerRole,
                STATUS_ASSIGNED, STATUS_IN_PROGRESS);
    }

    @Override
    public List<VolunteerAssignment> findCompletedByUserId(int userId, String volunteerRole)
            throws SQLException {
        return findAssignments(SELECT_OWN_COMPLETED_SQL, userId, volunteerRole,
                STATUS_COMPLETED);
    }

    @Override
    public int countActiveByUserId(int userId, String volunteerRole) throws SQLException {
        return count(COUNT_OWN_ACTIVE_SQL, userId, volunteerRole,
                STATUS_ASSIGNED, STATUS_IN_PROGRESS);
    }

    @Override
    public int countCompletedByUserId(int userId, String volunteerRole) throws SQLException {
        return count(COUNT_OWN_COMPLETED_SQL, userId, volunteerRole, STATUS_COMPLETED);
    }

    @Override
    public boolean startAssignment(int userId, String volunteerRole, int assignmentId)
            throws SQLException {
        return changeStatus(START_SQL, userId, volunteerRole, assignmentId,
                STATUS_ASSIGNED, STATUS_IN_PROGRESS);
    }

    @Override
    public boolean completeAssignment(int userId, String volunteerRole, int assignmentId)
            throws SQLException {
        return changeStatus(COMPLETE_SQL, userId, volunteerRole, assignmentId,
                STATUS_IN_PROGRESS, STATUS_COMPLETED);
    }

    /** Changes the row only while it is the volunteer's own and still has oldStatus. */
    private boolean changeStatus(String sql, int userId, String volunteerRole,
                                 int assignmentId, String oldStatus, String newStatus)
            throws SQLException {
        try (Connection connection = getConnection()) {
            connection.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            connection.setAutoCommit(false);

            try {
                Integer volunteerId
                        = lockApprovedProfile(connection, userId, volunteerRole);
                boolean changed = false;

                if (volunteerId != null) {
                    try (PreparedStatement statement = connection.prepareStatement(sql)) {
                        setValues(statement, newStatus, assignmentId, volunteerId, oldStatus);
                        changed = statement.executeUpdate() == 1;
                    }
                }

                connection.commit();
                return changed;

            } catch (SQLException | RuntimeException e) {
                rollback(connection, e);
                throw e;
            }
        }
    }

    private boolean lockCoordinator(Connection connection, int userId, String role)
            throws SQLException {
        return readFirstNumber(connection, LOCK_COORDINATOR_SQL, userId, role) != null;
    }

    /** Finds the account first, because the account row must be locked before the profile. */
    private boolean lockVolunteer(Connection connection, int volunteerId, String role)
            throws SQLException {
        Integer userId = readFirstNumber(connection, SELECT_USER_ID_SQL, volunteerId);
        if (userId == null) {
            return false;
        }
        Integer lockedId = lockApprovedProfile(connection, userId, role);
        return lockedId != null && lockedId == volunteerId;
    }

    /** Returns the volunteer_id, or null when this person may not have or change tasks. */
    private Integer lockApprovedProfile(Connection connection, int userId, String role)
            throws SQLException {
        try (PreparedStatement statement
                     = connection.prepareStatement(LOCK_APPROVED_PROFILE_SQL)) {
            setValues(statement, userId, role, VolunteerDao.REGISTRATION_APPROVED);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() && ContactPolicy.isComplete(
                        resultSet.getString("phone"), resultSet.getString("location"))
                        ? resultSet.getInt("volunteer_id") : null;
            }
        }
    }

    /** No saved days or no saved times means not available, never "always available". */
    private boolean isAvailable(Connection connection, VolunteerAssignment assignment)
            throws SQLException {
        return readFirstNumber(connection, SELECT_AVAILABILITY_SQL,
                assignment.getVolunteerId(),
                assignment.getTaskDate().getDayOfWeek().getValue(),
                assignment.getTimeId()) != null;
    }

    private boolean hasConflict(Connection connection, int volunteerId, LocalDate taskDate,
                                int timeId) throws SQLException {
        return readFirstNumber(connection, SELECT_CONFLICT_SQL, volunteerId, taskDate, timeId,
                STATUS_ASSIGNED, STATUS_IN_PROGRESS) != null;
    }

    private int insertAssignment(Connection connection, VolunteerAssignment assignment)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                INSERT_ASSIGNMENT_SQL, Statement.RETURN_GENERATED_KEYS)) {

            setValues(statement, assignment.getVolunteerId(), assignment.getAssignedBy(),
                    assignment.getTaskName(), assignment.getDescription(),
                    assignment.getLocation(), assignment.getTaskDate(),
                    assignment.getTimeId());
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
            throw new SQLException("The new assignment ID was not returned.");
        }
    }

    private List<VolunteerAssignment> findAssignments(String sql, Object... values)
            throws SQLException {
        List<VolunteerAssignment> assignments = new ArrayList<>();

        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            setValues(statement, values);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    assignments.add(readAssignment(resultSet));
                }
            }
        }

        return assignments;
    }

    private int count(String sql, Object... values) throws SQLException {
        try (Connection connection = getConnection()) {
            return readFirstNumber(connection, sql, values);
        }
    }

    /** Returns the number in the first column of the first row, or null without a row. */
    private Integer readFirstNumber(Connection connection, String sql, Object... values)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            setValues(statement, values);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getInt(1) : null;
            }
        }
    }

    /** Puts the values into the ? places in the same order. */
    private void setValues(PreparedStatement statement, Object... values)
            throws SQLException {
        for (int i = 0; i < values.length; i++) {
            statement.setObject(i + 1, values[i]);
        }
    }

    private VolunteerAssignment readAssignment(ResultSet resultSet) throws SQLException {
        VolunteerAssignment assignment = new VolunteerAssignment(
                resultSet.getInt("volunteer_id"),
                resultSet.getInt("assigned_by"),
                resultSet.getString("task_name"),
                resultSet.getString("description"),
                resultSet.getString("location"),
                resultSet.getObject("task_date", LocalDate.class),
                resultSet.getInt("time_id"));
        assignment.setAssignmentId(resultSet.getInt("assignment_id"));
        assignment.setTimeName(resultSet.getString("time_name"));
        assignment.setStatus(resultSet.getString("status"));
        assignment.setCreatedAt(resultSet.getObject("created_at", LocalDateTime.class));
        assignment.setStartedAt(resultSet.getObject("started_at", LocalDateTime.class));
        assignment.setCompletedAt(resultSet.getObject("completed_at", LocalDateTime.class));
        return assignment;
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

package dao;

import database.DatabaseConnection;
import database.MySqlConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import model.AvailabilityOption;
import model.Skill;
import model.SkillsAvailability;

public class SkillsAvailabilityDaoImpl implements SkillsAvailabilityDao {

    private static final int MYSQL_DUPLICATE_ENTRY = 1062;
    private static final int ALL_VOLUNTEERS = 0;

    private static final String SELECT_VOLUNTEER_ID_SQL
            = "SELECT volunteer_id FROM volunteers WHERE user_id = ?";

    private static final String SELECT_ALL_VOLUNTEER_IDS_SQL
            = "SELECT v.volunteer_id FROM volunteers v "
            + "INNER JOIN users u ON v.user_id = u.id "
            + "WHERE LOWER(TRIM(u.role)) = LOWER(?) ORDER BY v.volunteer_id";

    // FOR UPDATE: the account and the profile stay unchanged until this transaction ends,
    // and a second save for the same volunteer waits for its turn.
    private static final String LOCK_PROFILE_SQL
            = "SELECT v.volunteer_id, v.phone, v.location FROM users u "
            + "INNER JOIN volunteers v ON v.user_id = u.id "
            + "WHERE u.id = ? AND LOWER(TRIM(u.role)) = LOWER(?) FOR UPDATE";

    private static final String SELECT_PREDEFINED_SKILLS_SQL
            = "SELECT skill_id, skill_name, is_predefined FROM skills "
            + "WHERE is_predefined = ? ORDER BY skill_id";

    private static final String SELECT_DAYS_SQL
            = "SELECT day_id AS option_id, day_name AS option_name "
            + "FROM availability_days ORDER BY day_id";

    private static final String SELECT_TIMES_SQL
            = "SELECT time_id AS option_id, time_name AS option_name "
            + "FROM availability_times ORDER BY time_id";

    private static final String VOLUNTEER_CONDITION = " WHERE m.volunteer_id = ?";

    private static final String SELECT_SKILL_MAPPINGS_SQL
            = "SELECT m.volunteer_id, s.skill_id, s.skill_name, s.is_predefined "
            + "FROM volunteer_skills m "
            + "INNER JOIN skills s ON m.skill_id = s.skill_id";

    private static final String ORDER_SKILL_MAPPINGS
            = " ORDER BY m.volunteer_id, s.is_predefined DESC, s.skill_id";

    private static final String SELECT_DAY_MAPPINGS_SQL
            = "SELECT m.volunteer_id, d.day_id AS option_id, d.day_name AS option_name "
            + "FROM volunteer_available_days m "
            + "INNER JOIN availability_days d ON m.day_id = d.day_id";

    private static final String SELECT_TIME_MAPPINGS_SQL
            = "SELECT m.volunteer_id, t.time_id AS option_id, t.time_name AS option_name "
            + "FROM volunteer_available_times m "
            + "INNER JOIN availability_times t ON m.time_id = t.time_id";

    private static final String ORDER_OPTION_MAPPINGS
            = " ORDER BY m.volunteer_id, option_id";

    private static final String SELECT_SKILL_ID_BY_NAME_SQL
            = "SELECT skill_id FROM skills WHERE LOWER(skill_name) = LOWER(?) "
            + "ORDER BY skill_id LIMIT 1";

    private static final String INSERT_SKILL_SQL
            = "INSERT INTO skills (skill_name, is_predefined) VALUES (?, ?)";

    private static final String DELETE_SKILLS_SQL
            = "DELETE FROM volunteer_skills WHERE volunteer_id = ?";

    private static final String DELETE_DAYS_SQL
            = "DELETE FROM volunteer_available_days WHERE volunteer_id = ?";

    private static final String DELETE_TIMES_SQL
            = "DELETE FROM volunteer_available_times WHERE volunteer_id = ?";

    private static final String INSERT_SKILL_MAPPING_SQL
            = "INSERT INTO volunteer_skills (volunteer_id, skill_id) VALUES (?, ?)";

    private static final String INSERT_DAY_MAPPING_SQL
            = "INSERT INTO volunteer_available_days (volunteer_id, day_id) VALUES (?, ?)";

    private static final String INSERT_TIME_MAPPING_SQL
            = "INSERT INTO volunteer_available_times (volunteer_id, time_id) VALUES (?, ?)";

    private final DatabaseConnection databaseConnection;

    public SkillsAvailabilityDaoImpl() {
        this(new MySqlConnection());
    }

    public SkillsAvailabilityDaoImpl(DatabaseConnection databaseConnection) {
        this.databaseConnection = databaseConnection;
    }

    @Override
    public List<Skill> findPredefinedSkills() throws SQLException {
        List<Skill> skills = new ArrayList<>();

        try (Connection connection = getConnection();
             PreparedStatement statement
                     = connection.prepareStatement(SELECT_PREDEFINED_SKILLS_SQL)) {

            statement.setBoolean(1, true);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    skills.add(readSkill(resultSet));
                }
            }
        }

        return skills;
    }

    @Override
    public List<AvailabilityOption> findAllDays() throws SQLException {
        return findOptions(SELECT_DAYS_SQL);
    }

    @Override
    public List<AvailabilityOption> findAllTimes() throws SQLException {
        return findOptions(SELECT_TIMES_SQL);
    }

    @Override
    public SkillsAvailability findByUserId(int userId) throws SQLException {
        try (Connection connection = getConnection()) {
            // One transaction, so skills, days and times all come from the same moment.
            connection.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
            connection.setAutoCommit(false);

            try {
                Integer volunteerId = findVolunteerId(connection, userId);
                SkillsAvailability selections = null;

                if (volunteerId != null) {
                    selections = createEmptySelections(volunteerId);
                    Map<Integer, SkillsAvailability> target = new LinkedHashMap<>();
                    target.put(volunteerId, selections);
                    readSelections(connection, volunteerId, target);
                }

                connection.commit();
                return selections;

            } catch (SQLException | RuntimeException e) {
                rollback(connection, e);
                throw e;
            }
        }
    }

    @Override
    public List<SkillsAvailability> findForAllVolunteers(String volunteerRole)
            throws SQLException {
        try (Connection connection = getConnection()) {
            connection.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
            connection.setAutoCommit(false);

            try {
                Map<Integer, SkillsAvailability> selections = new LinkedHashMap<>();

                try (PreparedStatement statement
                             = connection.prepareStatement(SELECT_ALL_VOLUNTEER_IDS_SQL)) {

                    statement.setString(1, volunteerRole);

                    try (ResultSet resultSet = statement.executeQuery()) {
                        while (resultSet.next()) {
                            int volunteerId = resultSet.getInt("volunteer_id");
                            selections.put(volunteerId, createEmptySelections(volunteerId));
                        }
                    }
                }

                readSelections(connection, ALL_VOLUNTEERS, selections);
                connection.commit();
                return new ArrayList<>(selections.values());

            } catch (SQLException | RuntimeException e) {
                rollback(connection, e);
                throw e;
            }
        }
    }

    @Override
    public boolean saveForUser(int userId, String requiredRole,
                               SkillsAvailability selections) throws SQLException {
        try (Connection connection = getConnection()) {
            // READ COMMITTED lets this save see a custom skill another volunteer just added.
            connection.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            connection.setAutoCommit(false);

            try {
                Integer volunteerId = lockProfile(connection, userId, requiredRole);

                if (volunteerId == null) {
                    connection.rollback();
                    return false;
                }

                replaceMappings(connection, volunteerId,
                        DELETE_SKILLS_SQL, INSERT_SKILL_MAPPING_SQL,
                        resolveSkillIds(connection, selections.getSkills()));
                replaceMappings(connection, volunteerId,
                        DELETE_DAYS_SQL, INSERT_DAY_MAPPING_SQL,
                        getOptionIds(selections.getDays()));
                replaceMappings(connection, volunteerId,
                        DELETE_TIMES_SQL, INSERT_TIME_MAPPING_SQL,
                        getOptionIds(selections.getTimes()));

                connection.commit();
                return true;

            } catch (SQLException | RuntimeException e) {
                rollback(connection, e);
                throw e;
            }
        }
    }

    private Integer findVolunteerId(Connection connection, int userId) throws SQLException {
        try (PreparedStatement statement
                     = connection.prepareStatement(SELECT_VOLUNTEER_ID_SQL)) {
            statement.setInt(1, userId);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getInt("volunteer_id") : null;
            }
        }
    }

    /**
     * Returns the volunteer_id, or null when this account may not save. The contact details
     * must be valid. Whether the registration is pending or approved does not matter.
     */
    private Integer lockProfile(Connection connection, int userId, String requiredRole)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(LOCK_PROFILE_SQL)) {
            statement.setInt(1, userId);
            statement.setString(2, requiredRole);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() && ContactPolicy.isComplete(
                        resultSet.getString("phone"), resultSet.getString("location"))
                        ? resultSet.getInt("volunteer_id") : null;
            }
        }
    }

    private Set<Integer> resolveSkillIds(Connection connection, List<Skill> skills)
            throws SQLException {
        Set<Integer> skillIds = new LinkedHashSet<>();
        List<String> newNames = new ArrayList<>();

        for (Skill skill : skills) {
            if (skill.getSkillId() > 0) {
                skillIds.add(skill.getSkillId());
            } else {
                newNames.add(skill.getSkillName());
            }
        }

        // The same order in every save, so two volunteers cannot block each other.
        newNames.sort(String.CASE_INSENSITIVE_ORDER);

        for (String name : newNames) {
            skillIds.add(resolveCustomSkillId(connection, name));
        }

        return skillIds;
    }

    private int resolveCustomSkillId(Connection connection, String name)
            throws SQLException {
        Integer existingId = findSkillIdByName(connection, name);
        if (existingId != null) {
            return existingId;
        }

        try (PreparedStatement statement = connection.prepareStatement(
                INSERT_SKILL_SQL, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, name);
            statement.setBoolean(2, false);
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
            throw new SQLException("The new skill ID was not returned.");

        } catch (SQLException e) {
            if (e.getErrorCode() != MYSQL_DUPLICATE_ENTRY) {
                throw e;
            }

            // Another volunteer added the same skill a moment earlier, so use that one.
            existingId = findSkillIdByName(connection, name);
            if (existingId == null) {
                throw e;
            }
            return existingId;
        }
    }

    private Integer findSkillIdByName(Connection connection, String name)
            throws SQLException {
        try (PreparedStatement statement
                     = connection.prepareStatement(SELECT_SKILL_ID_BY_NAME_SQL)) {
            statement.setString(1, name);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getInt("skill_id") : null;
            }
        }
    }

    private void replaceMappings(Connection connection, int volunteerId,
                                 String deleteSql, String insertSql, Set<Integer> ids)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(deleteSql)) {
            statement.setInt(1, volunteerId);
            statement.executeUpdate();
        }

        if (ids.isEmpty()) {
            return;
        }

        try (PreparedStatement statement = connection.prepareStatement(insertSql)) {
            for (int id : ids) {
                statement.setInt(1, volunteerId);
                statement.setInt(2, id);
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    private void readSelections(Connection connection, int volunteerId,
                                Map<Integer, SkillsAvailability> target)
            throws SQLException {
        try (PreparedStatement statement = prepareMappingQuery(connection,
                SELECT_SKILL_MAPPINGS_SQL, ORDER_SKILL_MAPPINGS, volunteerId);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                SkillsAvailability selections = target.get(resultSet.getInt("volunteer_id"));
                if (selections != null) {
                    selections.getSkills().add(readSkill(resultSet));
                }
            }
        }

        try (PreparedStatement statement = prepareMappingQuery(connection,
                SELECT_DAY_MAPPINGS_SQL, ORDER_OPTION_MAPPINGS, volunteerId);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                SkillsAvailability selections = target.get(resultSet.getInt("volunteer_id"));
                if (selections != null) {
                    selections.getDays().add(readOption(resultSet));
                }
            }
        }

        try (PreparedStatement statement = prepareMappingQuery(connection,
                SELECT_TIME_MAPPINGS_SQL, ORDER_OPTION_MAPPINGS, volunteerId);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                SkillsAvailability selections = target.get(resultSet.getInt("volunteer_id"));
                if (selections != null) {
                    selections.getTimes().add(readOption(resultSet));
                }
            }
        }
    }

    private PreparedStatement prepareMappingQuery(Connection connection, String selectSql,
                                                  String orderSql, int volunteerId)
            throws SQLException {
        if (volunteerId == ALL_VOLUNTEERS) {
            return connection.prepareStatement(selectSql + orderSql);
        }

        PreparedStatement statement = connection.prepareStatement(
                selectSql + VOLUNTEER_CONDITION + orderSql);
        try {
            statement.setInt(1, volunteerId);
            return statement;
        } catch (SQLException e) {
            statement.close();
            throw e;
        }
    }

    private List<AvailabilityOption> findOptions(String sql) throws SQLException {
        List<AvailabilityOption> options = new ArrayList<>();

        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                options.add(readOption(resultSet));
            }
        }

        return options;
    }

    private Set<Integer> getOptionIds(List<AvailabilityOption> options) {
        Set<Integer> ids = new LinkedHashSet<>();
        for (AvailabilityOption option : options) {
            ids.add(option.getOptionId());
        }
        return ids;
    }

    private SkillsAvailability createEmptySelections(int volunteerId) {
        SkillsAvailability selections = new SkillsAvailability();
        selections.setVolunteerId(volunteerId);
        return selections;
    }

    private Skill readSkill(ResultSet resultSet) throws SQLException {
        return new Skill(
                resultSet.getInt("skill_id"),
                resultSet.getString("skill_name"),
                resultSet.getBoolean("is_predefined"));
    }

    private AvailabilityOption readOption(ResultSet resultSet) throws SQLException {
        return new AvailabilityOption(
                resultSet.getInt("option_id"),
                resultSet.getString("option_name"));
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

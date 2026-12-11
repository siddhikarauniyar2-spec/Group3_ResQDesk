package dao;

import database.DatabaseConnection;
import database.MySqlConnection;
import model.PasswordUtil;
import model.Role;
import model.User;
import model.UserData;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;

/**
 * Data access object for the {@code resqdesk_db.users} table.
 *
 * <p>Public API (unchanged, so both teammate flows keep compiling):
 * <ul>
 *   <li>{@link #registerUser(UserData)}: used by RegisterController, returns boolean</li>
 *   <li>{@link #findByEmail(String)}: used by AuthController, returns User or null</li>
 *   <li>{@link #add(User)}: used by AuthController, returns the saved User</li>
 * </ul>
 *
 * <p><b>Password contract (differs per entry point, by design):</b>
 * <ul>
 *   <li>{@code registerUser(UserData)}: RegisterController passes the PLAINTEXT
 *       password ({@code UserData.getPassword()}). It is ALWAYS hashed here, with
 *       no prefix check, so a password like "$2a$mypassword" is hashed like any other.</li>
 *   <li>{@code add(User)}: AuthController.register already calls
 *       {@code PasswordUtil.hash(password)} and puts the result in the User's
 *       password-hash field. It is therefore NEVER hashed again here. Instead it
 *       must be a complete, well-formed bcrypt hash (see {@link #BCRYPT_HASH});
 *       anything else is rejected rather than stored, so a plaintext value cannot
 *       slip into the database through this method.</li>
 * </ul>
 * [VERIFY IN PasswordUtil.java] That {@code hash(char[])} returns standard bcrypt
 * ("$2a$", "$2b$" or "$2y$", a 2-digit cost, then 53 characters of [./A-Za-z0-9]),
 * and that {@code verify(char[], String)} checks against that same format. If the
 * format differs, {@code add(User)} will reject every registration (it fails
 * closed). Adjust {@link #BCRYPT_HASH} to match; AuthController needs no change.
 *
 * <p><b>Role contract:</b> roles are stored as the canonical {@code Role.name()}
 * so that {@code Role.valueOf(...)} in {@link #findByEmail(String)} always works.
 * RegisterController submits the labels "Citizen" and "Volunteer", which become
 * CITIZEN and VOLUNTEER after normalization (trim, uppercase, spaces and hyphens
 * to underscores). [VERIFY IN Role.java] That constants named CITIZEN and
 * VOLUNTEER exist.
 */
public class UserDAO {

    private static final Logger LOGGER = Logger.getLogger(UserDAO.class.getName());

    /** MySQL error code for "Duplicate entry '...' for key '...'". */
    private static final int MYSQL_DUPLICATE_ENTRY = 1062;

    /** Column limits taken from the users table schema. */
    private static final int MAX_NAME_LENGTH = 150;
    private static final int MAX_EMAIL_LENGTH = 150;

    private static final int NO_ID = -1;

    /**
     * Full bcrypt format: version, 2-digit cost, 22-char salt + 31-char hash
     * (53 characters in total). Matched against the whole string, never a prefix.
     * [VERIFY IN PasswordUtil.java]
     */
    private static final Pattern BCRYPT_HASH =
            Pattern.compile("^\\$2[aby]\\$\\d{2}\\$[./A-Za-z0-9]{53}$");

    private static final String SQL_INSERT =
            "INSERT INTO users (name, email, password, role) VALUES (?, ?, ?, ?)";

    private static final String SQL_FIND_BY_EMAIL =
            "SELECT id, name, email, password, role FROM users WHERE email = ?";

    private final DatabaseConnection dbConnection;

    public UserDAO() {
        dbConnection = new MySqlConnection();
    }

    // ------------------------------------------------------------------
    // Public API
    // ------------------------------------------------------------------

    /**
     * Registers a new user from the registration form.
     * The password in {@code user.getPassword()} must be PLAINTEXT; it is always hashed here.
     *
     * @return true if the user was inserted; false for invalid input, a
     *         duplicate email, or any database failure (the reason is logged).
     */
    public boolean registerUser(UserData user) {
        if (user == null) {
            LOGGER.warning("Registration rejected: user data is null.");
            return false;
        }

        try {
            String name = requireText(user.getName(), "Name", MAX_NAME_LENGTH);
            String email = requireEmail(user.getEmail());
            Role role = parseRole(user.getRole());
            String hash = hashPassword(user.getPassword());

            insertUser(name, email, hash, role);
            return true;
        } catch (IllegalArgumentException e) {
            LOGGER.log(Level.WARNING, "Registration rejected: {0}", e.getMessage());
            return false;
        } catch (SQLException e) {
            if (isDuplicateEntry(e)) {
                LOGGER.info("Registration rejected: an account with this email already exists.");
            } else {
                LOGGER.log(Level.SEVERE, "Database error during registration.", e);
            }
            return false;
        }
    }

    /**
     * Looks up a user by email (case-insensitive, surrounding spaces ignored).
     *
     * @return the user, or null if no account has that email
     * @throws RuntimeException      on a database error
     * @throws IllegalStateException if the stored role is not a known Role
     */
    public User findByEmail(String email) {
        String normalizedEmail = normalizeEmail(email);
        if (normalizedEmail == null || normalizedEmail.isEmpty()) {
            return null;
        }

        try (Connection c = openRequiredConnection();
             PreparedStatement ps = c.prepareStatement(SQL_FIND_BY_EMAIL)) {
            ps.setString(1, normalizedEmail);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new User(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getString("email"),
                        rs.getString("password"),
                        parseStoredRole(rs.getString("role"))
                );
            }
        } catch (SQLException e) {
            throw new RuntimeException("Database error while looking up user.", e);
        }
    }

    /**
     * Creates a new user. {@code u.getPasswordHash()} must ALREADY be a bcrypt hash
     * (AuthController.register hashes it before calling this method). It is stored
     * as-is and never re-hashed; a value that is not a well-formed bcrypt hash is
     * rejected. On success the same object is updated with the generated id and
     * the normalized email.
     *
     * @throws IllegalArgumentException on invalid input, a non-hash password, or a duplicate email
     * @throws RuntimeException         on any other database error
     */
    public User add(User u) {
        if (u == null) {
            throw new IllegalArgumentException("User cannot be null.");
        }

        String name = requireText(u.getFullName(), "Name", MAX_NAME_LENGTH);
        String email = requireEmail(u.getEmail());
        if (u.getRole() == null) {
            throw new IllegalArgumentException("Role cannot be empty.");
        }
        Role role = u.getRole();
        String hash = requirePreHashed(u.getPasswordHash());

        try {
            int id = insertUser(name, email, hash, role);
            if (id != NO_ID) {
                u.setId(id);
            }
            u.setEmail(email);
            return u;
        } catch (SQLException e) {
            if (isDuplicateEntry(e)) {
                throw new IllegalArgumentException("An account with this email already exists.", e);
            }
            throw new RuntimeException("Database error while creating user.", e);
        }
    }

    // ------------------------------------------------------------------
    // Shared insert logic (used by registerUser and add)
    // ------------------------------------------------------------------

    /**
     * Inserts one row and returns the generated id, or {@link #NO_ID} if the
     * driver did not return one. Expects already-validated, normalized values
     * and a password that is already hashed.
     */
    private int insertUser(String name, String email, String passwordHash, Role role)
            throws SQLException {
        try (Connection c = openRequiredConnection();
             PreparedStatement ps = c.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setString(2, email);
            ps.setString(3, passwordHash);
            ps.setString(4, role.name());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : NO_ID;
            }
        }
    }

    /**
     * Opens a connection and treats null as a failure, so all three public
     * methods handle "no connection" the same way (via SQLException).
     * [VERIFY IN MySqlConnection.java] Whether openConnection() can return null
     * or throws on failure. Both cases are covered here.
     */
    private Connection openRequiredConnection() throws SQLException {
        Connection c = dbConnection.openConnection();
        if (c == null) {
            throw new SQLException("Could not open a database connection.");
        }
        return c;
    }

    private boolean isDuplicateEntry(SQLException e) {
        return e.getErrorCode() == MYSQL_DUPLICATE_ENTRY;
    }

    // ------------------------------------------------------------------
    // Normalization, validation, hashing
    // ------------------------------------------------------------------

    private String normalizeEmail(String email) {
        if (email == null) {
            return null;
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String requireEmail(String email) {
        String normalized = normalizeEmail(email);
        if (normalized == null || normalized.isEmpty()) {
            throw new IllegalArgumentException("Email cannot be empty.");
        }
        if (normalized.length() > MAX_EMAIL_LENGTH) {
            throw new IllegalArgumentException(
                    "Email must be at most " + MAX_EMAIL_LENGTH + " characters.");
        }
        return normalized;
    }

    private String requireText(String value, String fieldName, int maxLength) {
        String trimmed = value == null ? null : value.trim();
        if (trimmed == null || trimmed.isEmpty()) {
            throw new IllegalArgumentException(fieldName + " cannot be empty.");
        }
        if (trimmed.length() > maxLength) {
            throw new IllegalArgumentException(
                    fieldName + " must be at most " + maxLength + " characters.");
        }
        return trimmed;
    }

    /**
     * Normalizes a role label to an enum constant name and parses it.
     * [VERIFY IN Role.java] The constants must match the normalized labels.
     */
    private Role parseRole(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new IllegalArgumentException("Role cannot be empty.");
        }
        String constantName = raw.trim().toUpperCase(Locale.ROOT).replaceAll("[\\s-]+", "_");
        try {
            return Role.valueOf(constantName);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unrecognized role: " + raw.trim(), e);
        }
    }

    /** Same as parseRole, but for values read from the database. */
    private Role parseStoredRole(String raw) {
        try {
            return parseRole(raw);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException(
                    "Stored user has an unrecognized role: " + raw, e);
        }
    }

    /**
     * Hashes a PLAINTEXT password (registerUser path only). Always hashes; never
     * trusts a "$2a$"-style prefix to mean the value is already a hash.
     * [VERIFY IN PasswordUtil.java] hash(char[]) returns a String, as in the
     * earlier UserDAO. The buffer is zeroed afterwards; harmless if hash(char[])
     * already clears it. The original String stays in memory until garbage
     * collected; Java cannot wipe it.
     */
    private String hashPassword(String plainPassword) {
        if (plainPassword == null || plainPassword.isEmpty()) {
            throw new IllegalArgumentException("Password cannot be empty.");
        }
        char[] chars = plainPassword.toCharArray();
        try {
            return PasswordUtil.hash(chars);
        } finally {
            Arrays.fill(chars, '\0');
        }
    }

    /**
     * Accepts a password for add(User) only if it is a complete bcrypt hash.
     * The value is never echoed in the error message.
     * [VERIFY IN PasswordUtil.java] See BCRYPT_HASH.
     */
    private String requirePreHashed(String value) {
        if (value == null || !BCRYPT_HASH.matcher(value).matches()) {
            throw new IllegalArgumentException(
                    "Password must already be hashed before it is passed to add(User).");
        }
        return value;
    }
}
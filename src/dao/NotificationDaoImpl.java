package dao;

import database.DatabaseConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import model.Notification;
import model.NotificationAccount;

public class NotificationDaoImpl implements NotificationDao {

    private static final String INSERT_SQL
            = "INSERT INTO notifications (user_id, type, title, message, is_read) "
            + "VALUES (?, ?, ?, ?, ?)";

    private static final String SELECT_BY_USER_ID_SQL
            = "SELECT id, user_id, type, title, message, is_read, created_at "
            + "FROM notifications WHERE user_id = ? "
            + "ORDER BY created_at DESC, id DESC";

    private static final String COUNT_UNREAD_SQL
            = "SELECT COUNT(*) FROM notifications WHERE user_id = ? AND is_read = FALSE";

    private static final String MARK_AS_READ_SQL
            = "UPDATE notifications SET is_read = TRUE WHERE id = ? AND user_id = ?";

    private static final String MARK_ALL_AS_READ_SQL
            = "UPDATE notifications SET is_read = TRUE WHERE user_id = ? AND is_read = FALSE";

    private static final String SELECT_ACCOUNT_SQL
            = "SELECT id, name, role FROM users WHERE id = ?";

    private final DatabaseConnection databaseConnection;

    public NotificationDaoImpl(DatabaseConnection databaseConnection) {
        this.databaseConnection = databaseConnection;
    }

    @Override
    public boolean createNotification(Notification notification) throws SQLException {
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(INSERT_SQL)) {

            statement.setInt(1, notification.getUserId());
            statement.setString(2, notification.getType());
            statement.setString(3, notification.getTitle());
            statement.setString(4, notification.getMessage());
            statement.setBoolean(5, notification.isRead());

            return statement.executeUpdate() > 0;
        }
    }

    @Override
    public List<Notification> getNotificationsByUserId(int userId) throws SQLException {
        List<Notification> notifications = new ArrayList<>();

        try (Connection connection = getConnection();
             PreparedStatement statement
                     = connection.prepareStatement(SELECT_BY_USER_ID_SQL)) {

            statement.setInt(1, userId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    Notification notification = new Notification();
                    notification.setId(resultSet.getInt("id"));
                    notification.setUserId(resultSet.getInt("user_id"));
                    notification.setType(resultSet.getString("type"));
                    notification.setTitle(resultSet.getString("title"));
                    notification.setMessage(resultSet.getString("message"));
                    notification.setRead(resultSet.getBoolean("is_read"));

                    Timestamp createdAt = resultSet.getTimestamp("created_at");
                    if (createdAt != null) {
                        notification.setCreatedAt(createdAt.toLocalDateTime());
                    }

                    notifications.add(notification);
                }
            }
        }

        return notifications;
    }

    @Override
    public int getUnreadCount(int userId) throws SQLException {
        try (Connection connection = getConnection();
             PreparedStatement statement
                     = connection.prepareStatement(COUNT_UNREAD_SQL)) {

            statement.setInt(1, userId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getInt(1);
                }
                return 0;
            }
        }
    }

    @Override
    public boolean markAsRead(int notificationId, int userId) throws SQLException {
        try (Connection connection = getConnection();
             PreparedStatement statement
                     = connection.prepareStatement(MARK_AS_READ_SQL)) {

            statement.setInt(1, notificationId);
            statement.setInt(2, userId);

            return statement.executeUpdate() > 0;
        }
    }

    @Override
    public boolean markAllAsRead(int userId) throws SQLException {
        try (Connection connection = getConnection();
             PreparedStatement statement
                     = connection.prepareStatement(MARK_ALL_AS_READ_SQL)) {

            statement.setInt(1, userId);
            statement.executeUpdate();

            return true;
        }
    }

    @Override
    public NotificationAccount findAccount(int userId) throws SQLException {
        try (Connection connection = getConnection();
             PreparedStatement statement
                     = connection.prepareStatement(SELECT_ACCOUNT_SQL)) {

            statement.setInt(1, userId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return null;
                }

                NotificationAccount account = new NotificationAccount();
                account.setUserId(resultSet.getInt("id"));
                account.setName(resultSet.getString("name"));
                account.setRole(resultSet.getString("role"));
                return account;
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

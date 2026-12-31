package dao;

import java.sql.SQLException;
import java.util.List;
import model.Notification;
import model.NotificationAccount;

public interface NotificationDao {

    boolean createNotification(Notification notification) throws SQLException;

    List<Notification> getNotificationsByUserId(int userId) throws SQLException;

    int getUnreadCount(int userId) throws SQLException;

    boolean markAsRead(int notificationId, int userId) throws SQLException;

    boolean markAllAsRead(int userId) throws SQLException;

    /** Returns the name and role of the account, or null when users.id does not exist. */
    NotificationAccount findAccount(int userId) throws SQLException;
}

package dao;

import java.sql.SQLException;
import java.util.List;
import model.Notification;

public interface NotificationDao {

    boolean createNotification(Notification notification) throws SQLException;

    List<Notification> getNotificationsByUserId(int userId) throws SQLException;

    int getUnreadCount(int userId) throws SQLException;

    boolean markAsRead(int notificationId, int userId) throws SQLException;

    boolean markAllAsRead(int userId) throws SQLException;
}
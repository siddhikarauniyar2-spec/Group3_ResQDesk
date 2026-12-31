package dao;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import model.Notification;
import model.NotificationItem;

public class VolunteerNotificationSource implements NotificationSource {

    private final NotificationDao dao;
    private final int userId;

    /** userId is users.id of the volunteer who signed in. */
    public VolunteerNotificationSource(NotificationDao dao, int userId) {
        this.dao = dao;
        this.userId = userId;
    }

    @Override
    public List<NotificationItem> findAll() throws SQLException {
        List<NotificationItem> items = new ArrayList<>();
        for (Notification notification : dao.getNotificationsByUserId(userId)) {
            items.add(new NotificationItem(notification.getId(), notification.getType(),
                    notification.getTitle(), notification.getMessage(),
                    notification.isRead(), notification.getCreatedAt()));
        }
        return items;
    }

    @Override
    public void markRead(int notificationId) throws SQLException {
        dao.markAsRead(notificationId, userId);
    }

    @Override
    public void markAllRead() throws SQLException {
        dao.markAllAsRead(userId);
    }
}

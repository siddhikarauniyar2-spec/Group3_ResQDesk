package dao;

import java.sql.SQLException;
import java.util.List;
import model.NotificationItem;

/** Reads and changes the notifications of the signed-in user only. */
public interface NotificationSource {

    /** The newest notification comes first. */
    List<NotificationItem> findAll() throws SQLException;

    void markRead(int notificationId) throws SQLException;

    void markAllRead() throws SQLException;
}

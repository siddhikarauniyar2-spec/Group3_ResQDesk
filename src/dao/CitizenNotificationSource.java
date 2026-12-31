package dao;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import model.Citizen;
import model.CitizenAlert;
import model.CitizenNotification;
import model.NotificationItem;

public class CitizenNotificationSource implements NotificationSource {

    private final CitizenHomeDao dao;
    private final Citizen citizen;

    public CitizenNotificationSource(CitizenHomeDao dao, Citizen citizen) {
        this.dao = dao;
        this.citizen = citizen;
    }

    @Override
    public List<NotificationItem> findAll() throws SQLException {
        List<NotificationItem> items = new ArrayList<>();
        for (CitizenNotification notification : dao.findNotifications(citizen)) {
            CitizenAlert alert = notification.alert();
            items.add(new NotificationItem(alert.alertId(), alert.alertType(), alert.title(),
                    alert.message(), notification.readAt() != null, alert.createdAt()));
        }
        items.sort(Comparator.comparing(NotificationItem::time,
                        Comparator.nullsFirst(Comparator.<LocalDateTime>naturalOrder()))
                .thenComparing(NotificationItem::id).reversed());
        return items;
    }

    @Override
    public void markRead(int notificationId) throws SQLException {
        dao.markNotificationRead(citizen, notificationId);
    }

    @Override
    public void markAllRead() throws SQLException {
        dao.markNotificationsRead(citizen);
    }
}

package model;

import java.time.LocalDateTime;

/** One row of the Notifications screen, for a citizen or a volunteer. */
public record NotificationItem(int id, String type, String title, String message,
                               boolean read, LocalDateTime time) {
}

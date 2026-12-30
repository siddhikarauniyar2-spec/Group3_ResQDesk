package model;

import java.time.LocalDateTime;

public record CitizenNotification(int citizenId, int alertId, LocalDateTime readAt,
                                  LocalDateTime createdAt, CitizenAlert alert) {
}

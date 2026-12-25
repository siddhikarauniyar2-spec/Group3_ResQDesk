package model;

import java.time.LocalDateTime;

public record CitizenAlert(int alertId, Integer citizenId, Integer requestId,
                           String alertType, String severity, String title,
                           String message, boolean demo, LocalDateTime createdAt,
                           Integer wardNo, LocalDateTime expiresAt) {
}

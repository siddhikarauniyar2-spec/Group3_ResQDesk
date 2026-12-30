package model;

import java.time.LocalDateTime;

public record CitizenAidRequest(int requestId, int citizenId, String requestType,
                         int wardNo, int peopleCount, String description,
                         String urgency, String status, LocalDateTime submittedAt) {
}

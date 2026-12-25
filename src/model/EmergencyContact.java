package model;

import java.time.LocalDateTime;

public record EmergencyContact(int contactId, String serviceName, String category,
                               String phoneNumber, Integer wardNo,
                               LocalDateTime verifiedAt, String sourceUrl,
                               String serviceNote, Integer displayOrder) {
}

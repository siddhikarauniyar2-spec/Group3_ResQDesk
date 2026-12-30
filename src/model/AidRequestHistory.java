package model;

import java.time.LocalDateTime;

public record AidRequestHistory(int historyId, int requestId, String eventType,
                                String status, LocalDateTime eventAt, String remark) {
}
package com.psr.dto;

import com.psr.entity.ReportStatusHistory;
import java.time.LocalDateTime;
import java.util.Locale;

public record ReportHistoryEntryResponse(
    String previousStatus,
    String status,
    String actorType,
    String note,
    LocalDateTime changedAt
) {
    public static ReportHistoryEntryResponse from(ReportStatusHistory history) {
        String previous = history.getPreviousStatus();
        return new ReportHistoryEntryResponse(
            previous == null ? null : previous.toUpperCase(Locale.ROOT),
            history.getNewStatus().toUpperCase(Locale.ROOT),
            history.getActorType(),
            history.getNote(),
            history.getChangedAt());
    }
}

package com.psr.dto;

import com.psr.entity.Report;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Locale;

public record ReportResponse(
    String publicReference,
    String serviceCategory,
    String title,
    String description,
    String landmark,
    BigDecimal latitude,
    BigDecimal longitude,
    String locationSource,
    String status,
    LocalDateTime submittedAt,
    boolean hasPhoto,
    boolean contactAvailable
) {
    public static ReportResponse from(Report report) {
        String status = report.getStatus();
        return new ReportResponse(
            report.getPublicReference(), report.getServiceCategory(), report.getTitle(),
            report.getDescription(), report.getLandmark(), report.getLatitude(),
            report.getLongitude(), report.getLocationSource(),
            status == null ? null : status.toUpperCase(Locale.ROOT),
            report.getSubmittedAt(), report.hasPhoto(), report.hasContactConsent());
    }
}

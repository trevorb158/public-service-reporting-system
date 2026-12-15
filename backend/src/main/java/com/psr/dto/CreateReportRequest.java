package com.psr.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import java.math.BigDecimal;
import java.time.Instant;

public record CreateReportRequest(
    String serviceCategory,
    String title,
    String description,
    String landmark,
    BigDecimal latitude,
    BigDecimal longitude,
    String locationSource,
    Integer locationAccuracyM,
    Instant locationCapturedAt,
    Boolean locationConfirmed,
    Boolean sharingConsent,
    String sharingConsentPolicyVersion,
    Boolean contactConsent
) {
    public CreateReportRequest(String serviceCategory, String title, String description, String landmark,
            BigDecimal latitude, BigDecimal longitude, String locationSource, Integer locationAccuracyM,
            Instant locationCapturedAt, Boolean locationConfirmed, Boolean sharingConsent,
            String sharingConsentPolicyVersion) {
        this(serviceCategory, title, description, landmark, latitude, longitude, locationSource,
            locationAccuracyM, locationCapturedAt, locationConfirmed, sharingConsent, sharingConsentPolicyVersion, false);
    }

    @JsonAnySetter
    public void rejectUnknownField(String name, Object value) {
        throw new IllegalArgumentException("Unexpected report field");
    }
}

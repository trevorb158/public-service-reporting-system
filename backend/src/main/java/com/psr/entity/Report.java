package com.psr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "report")
public class Report {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long residentId;

    @Column(length = 36)
    private String requestKey;
    @Column(length = 64)
    private String requestFingerprint;

    @Column(nullable = false)
    private Long authorityId;

    @Column(nullable = false, length = 100)
    private String serviceCategory;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(length = 255)
    private String landmark;

    @Column(precision = 10, scale = 8)
    private BigDecimal latitude;

    @Column(precision = 11, scale = 8)
    private BigDecimal longitude;

    @Column(length = 50)
    private String locationSource;

    @Column(name = "location_accuracy_m")
    private Integer locationAccuracyM;
    private LocalDateTime locationConfirmedAt;
    private LocalDateTime locationCapturedAt;

    @Column(nullable = false, columnDefinition = "CHAR(32)")
    private String publicReference;

    private LocalDateTime sharingConsentAt;

    @Column(length = 50)
    private String sharingConsentPolicyVersion;

    @Column(length = 50)
    private String pilotAreaCode;

    @Column(length = 50)
    private String status;

    @Column(name = "contact_consent", nullable = false)
    private boolean contactConsent;

    @Column(name = "has_photo", nullable = false)
    private boolean hasPhoto;

    @Column(name = "photo_storage_key", length = 255)
    private String photoStorageKey;

    private LocalDateTime submittedAt;
    private LocalDateTime assignedAt;
    private LocalDateTime resolvedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    protected Report() {
    }

    public Report(Long residentId, Long authorityId, String serviceCategory, String title,
            String description, String landmark, BigDecimal latitude, BigDecimal longitude,
            String locationSource, Integer locationAccuracyM, LocalDateTime locationCapturedAt,
            String publicReference, String policyVersion, String pilotAreaCode, LocalDateTime now) {
        this.residentId = residentId;
        this.authorityId = authorityId;
        this.serviceCategory = serviceCategory;
        this.title = title;
        this.description = description;
        this.landmark = landmark;
        this.latitude = latitude;
        this.longitude = longitude;
        this.locationSource = locationSource;
        this.locationAccuracyM = locationAccuracyM;
        this.locationConfirmedAt = now;
        this.locationCapturedAt = locationCapturedAt;
        this.publicReference = publicReference;
        this.sharingConsentAt = now;
        this.sharingConsentPolicyVersion = policyVersion;
        this.pilotAreaCode = pilotAreaCode;
        this.status = "submitted";
        this.submittedAt = now;
        this.assignedAt = now;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void setRequestIdentity(String key, String fingerprint) {
        this.requestKey = key; this.requestFingerprint = fingerprint;
    }
    public String getRequestFingerprint() { return requestFingerprint; }
    public Long getId() { return id; }
    public String getPublicReference() { return publicReference; }
    public String getServiceCategory() { return serviceCategory; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getLandmark() { return landmark; }
    public BigDecimal getLatitude() { return latitude; }
    public BigDecimal getLongitude() { return longitude; }
    public String getLocationSource() { return locationSource; }
    public String getStatus() { return status; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public Long getResidentId() { return residentId; }
    public boolean hasContactConsent() { return contactConsent; }
    public void setContactConsent(boolean consent) { this.contactConsent = consent; }
    public boolean hasPhoto() { return hasPhoto; }
    public String getPhotoStorageKey() { return photoStorageKey; }

    public void attachPhoto(String storageKey) {
        if (storageKey == null || !storageKey.matches("[0-9a-f-]{36}\\.(jpg|png)")) {
            throw new IllegalArgumentException("Invalid generated photo storage key");
        }
        this.photoStorageKey = storageKey;
        this.hasPhoto = true;
    }

    public void transitionTo(String nextStatus, LocalDateTime changedAt) {
        this.status = nextStatus;
        this.updatedAt = changedAt;
        if ("resolved".equals(nextStatus)) {
            this.resolvedAt = changedAt;
        }
    }
}

package com.psr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "report_status_history")
public class ReportStatusHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long reportId;

    @Column(nullable = false, length = 50)
    private String newStatus;

    @Column(length = 50)
    private String previousStatus;

    private Long changedByResidentId;
    private Long changedByAuthorityId;
    private Long changedByStaffId;

    @Column(columnDefinition = "TEXT")
    private String note;
    private LocalDateTime changedAt;

    protected ReportStatusHistory() {
    }

    public ReportStatusHistory(Long reportId, Long residentId, LocalDateTime changedAt) {
        this.reportId = reportId;
        this.newStatus = "submitted";
        this.changedByResidentId = residentId;
        this.changedAt = changedAt;
    }

    public ReportStatusHistory(Long reportId, String previousStatus, String newStatus,
            Long staffId, String note, LocalDateTime changedAt) {
        this.reportId = reportId;
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
        this.changedByStaffId = staffId;
        this.note = note;
        this.changedAt = changedAt;
    }

    public String getPreviousStatus() { return previousStatus; }
    public String getNewStatus() { return newStatus; }
    public String getNote() { return note; }
    public LocalDateTime getChangedAt() { return changedAt; }

    public String getActorType() {
        if (changedByStaffId != null) return "AUTHORITY_STAFF";
        if (changedByAuthorityId != null) return "AUTHORITY";
        if (changedByResidentId != null) return "RESIDENT";
        return "UNKNOWN";
    }
}

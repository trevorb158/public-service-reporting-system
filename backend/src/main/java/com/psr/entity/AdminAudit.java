package com.psr.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "admin_audit")
public class AdminAudit {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 80)
    private String actor;
    @Column(nullable = false, length = 40)
    private String action;
    @Column(nullable = false)
    private Long targetId;
    @Column(nullable = false)
    private LocalDateTime recordedAt;
    protected AdminAudit() { }
    public AdminAudit(String actor, String action, Long targetId) {
        this.actor = actor; this.action = action; this.targetId = targetId;
        this.recordedAt = LocalDateTime.now(ZoneOffset.UTC);
    }
    public Long getId() { return id; }
    public String getActor() { return actor; }
    public String getAction() { return action; }
    public Long getTargetId() { return targetId; }
    public LocalDateTime getRecordedAt() { return recordedAt; }
}

package com.psr.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * AuthorityStaff: a staff member authorized to manage reports for one authority.
 * Staff accounts are provisioned privately; there is no public staff registration.
 */
@Entity
@Table(name = "authority_staff")
public class AuthorityStaff {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String username;

    @Column(nullable = false, length = 255)
    private String passwordHash;

    @Column(length = 255)
    private String fullName;

    @Column(nullable = false)
    private Long authorityId;

    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false)
    private long sessionVersion;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    public AuthorityStaff() {
    }

    public AuthorityStaff(String username, String passwordHash, String fullName, Long authorityId) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.authorityId = authorityId;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public boolean isActive() { return active; }
    public void setActive(boolean active) {
        if (this.active != active) { this.active = active; this.sessionVersion++; }
    }
    public long getSessionVersion() { return sessionVersion; }

    public Long getAuthorityId() {
        return authorityId;
    }

    public void setAuthorityId(Long authorityId) {
        this.authorityId = authorityId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}

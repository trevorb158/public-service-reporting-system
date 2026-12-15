package com.psr.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "account_recovery")
public class AccountRecovery {
    @Id @Column(length = 80)
    private String principal;
    @Column(nullable = false, length = 64)
    private String codeHash;
    @Column(nullable = false)
    private LocalDateTime expiresAt;
    protected AccountRecovery() { }
    public AccountRecovery(String principal, String codeHash, LocalDateTime expiresAt) {
        this.principal = principal; this.codeHash = codeHash; this.expiresAt = expiresAt;
    }
    public String getCodeHash() { return codeHash; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
}

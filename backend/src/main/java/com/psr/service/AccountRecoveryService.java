package com.psr.service;

import com.psr.entity.AccountRecovery;
import com.psr.repository.AccountRecoveryRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HexFormat;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountRecoveryService {
    private final AccountRecoveryRepository codes;
    private final AccountSecurityService accounts;
    private final UserDetailsService users;
    private final SecureRandom random = new SecureRandom();

    public AccountRecoveryService(AccountRecoveryRepository codes, AccountSecurityService accounts, UserDetailsService users) {
        this.codes = codes; this.accounts = accounts; this.users = users;
    }

    private String hash(String code) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(code.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) { throw new IllegalStateException(exception); }
    }

    @Transactional
    public String issue(String principal, String password) {
        if (!accounts.verifyPassword(principal, password)) throw new IllegalArgumentException("Current password is incorrect.");
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String code = HexFormat.of().formatHex(bytes);
        codes.save(new AccountRecovery(principal, hash(code), LocalDateTime.now(ZoneOffset.UTC).plusDays(90)));
        return code;
    }

    @Transactional
    public boolean recover(String username, String code, String replacement) {
        if (username == null || username.length() > 100 || code == null || !code.matches("[0-9a-f]{64}")) return false;
        String principal;
        try { principal = users.loadUserByUsername(username).getUsername(); }
        catch (UsernameNotFoundException exception) { return false; }
        var saved = codes.lockForUpdate(principal);
        if (saved.isEmpty() || !saved.get().getExpiresAt().isAfter(LocalDateTime.now(ZoneOffset.UTC))) return false;
        if (!MessageDigest.isEqual(hash(code).getBytes(StandardCharsets.US_ASCII),
                saved.get().getCodeHash().getBytes(StandardCharsets.US_ASCII))) return false;
        accounts.replacePassword(principal, replacement);
        return true;
    }
}

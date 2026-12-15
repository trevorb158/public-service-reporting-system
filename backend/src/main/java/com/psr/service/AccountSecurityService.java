package com.psr.service;

import com.psr.repository.AuthorityStaffRepository;
import com.psr.repository.AccountRecoveryRepository;
import com.psr.repository.ResidentRepository;
import com.psr.repository.SystemAdminRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountSecurityService {
    private final ResidentRepository residents;
    private final AuthorityStaffRepository staff;
    private final SystemAdminRepository admins;
    private final PasswordEncoder encoder;
    private final AccountRecoveryRepository recovery;

    public AccountSecurityService(ResidentRepository residents, AuthorityStaffRepository staff,
            SystemAdminRepository admins, PasswordEncoder encoder, AccountRecoveryRepository recovery) {
        this.residents = residents; this.staff = staff; this.admins = admins; this.encoder = encoder; this.recovery = recovery;
    }

    private Long principalId(String principal, String prefix, String suffix) {
        if (principal == null || !principal.matches(prefix + "[1-9][0-9]*" + suffix)) return null;
        try { return Long.valueOf(principal.substring(prefix.length(), principal.length() - suffix.length())); }
        catch (NumberFormatException exception) { return null; }
    }

    public Optional<String> passwordHash(String principal) {
        Long resident = principalId(principal, "RESIDENT_", "");
        if (resident != null) return residents.findById(resident).map(r -> r.getPasswordHash());
        Long officer = staffId(principal);
        if (officer != null) return staff.findById(officer).filter(s -> s.isActive()).map(s -> s.getPasswordHash());
        Long admin = principalId(principal, "ADMIN_", "");
        if (admin != null) return admins.findById(admin).map(a -> a.getPasswordHash());
        return Optional.empty();
    }

    private Long staffId(String principal) {
        if (principal == null || !principal.matches("STAFF_[1-9][0-9]*_AUTH_[1-9][0-9]*")) return null;
        try { return Long.valueOf(principal.substring(6, principal.indexOf("_AUTH_"))); }
        catch (NumberFormatException exception) { return null; }
    }

    public Optional<String> fingerprint(String principal) {
        return passwordHash(principal).map(hash -> {
            try {
                Long officer = staffId(principal);
                long version = officer == null ? 0 : staff.findById(officer).orElseThrow().getSessionVersion();
                return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest((hash + ":" + version).getBytes(StandardCharsets.UTF_8)));
            } catch (NoSuchAlgorithmException exception) { throw new IllegalStateException(exception); }
        });
    }

    @Transactional
    public void changePassword(String principal, String current, String replacement) {
        if (current == null || current.getBytes(StandardCharsets.UTF_8).length > 72
                || replacement == null || replacement.isBlank() || replacement.length() < 8
                || replacement.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Use a new password of at least 8 characters and at most 72 UTF-8 bytes.");
        }
        String hash = passwordHash(principal).orElseThrow(() -> new IllegalArgumentException("Account unavailable."));
        if (!encoder.matches(current, hash)) throw new IllegalArgumentException("Current password is incorrect.");
        if (encoder.matches(replacement, hash)) throw new IllegalArgumentException("Choose a different password.");
        replacePassword(principal, replacement);
    }

    public boolean verifyPassword(String principal, String password) {
        if (password == null || password.getBytes(StandardCharsets.UTF_8).length > 72) return false;
        return passwordHash(principal).map(hash -> encoder.matches(password, hash)).orElse(false);
    }

    /** Called inside an authenticated change or a validated recovery transaction. */
    @Transactional
    public void replacePassword(String principal, String replacement) {
        if (replacement == null || replacement.isBlank() || replacement.length() < 8 || replacement.getBytes(StandardCharsets.UTF_8).length > 72)
            throw new IllegalArgumentException("Use a new password of at least 8 characters and at most 72 UTF-8 bytes.");
        if (passwordHash(principal).isEmpty()) throw new IllegalArgumentException("Account unavailable.");
        String encoded = encoder.encode(replacement);
        Long resident = principalId(principal, "RESIDENT_", "");
        Long officer = staffId(principal);
        Long admin = principalId(principal, "ADMIN_", "");
        if (resident != null) {
            var account = residents.findById(resident).orElseThrow();
            account.setPasswordHash(encoded); residents.save(account);
        } else if (officer != null) {
            var account = staff.findById(officer).orElseThrow();
            account.setPasswordHash(encoded); staff.save(account);
        } else if (admin != null) {
            var account = admins.findById(admin).orElseThrow();
            account.setPasswordHash(encoded); admins.save(account);
        } else throw new IllegalArgumentException("Account unavailable.");
        recovery.deleteById(principal);
    }

    @Transactional
    public void setStaffActive(Long id, boolean active) {
        var account = staff.findById(id).orElseThrow(() -> new IllegalArgumentException("Staff account not found."));
        account.setActive(active);
        staff.save(account);
        recovery.deleteById("STAFF_" + id + "_AUTH_" + account.getAuthorityId());
    }
}

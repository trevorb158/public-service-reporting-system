package com.psr.service;

import com.psr.entity.SystemAdmin;
import com.psr.repository.SystemAdminRepository;
import com.psr.repository.AuthorityStaffRepository;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class SystemAdminService {
    private final SystemAdminRepository admins;
    private final PasswordEncoder encoder;
    private final AuthorityStaffRepository staff;
    public SystemAdminService(SystemAdminRepository admins, AuthorityStaffRepository staff, PasswordEncoder encoder) {
        this.admins = admins; this.staff = staff; this.encoder = encoder;
    }
    public Optional<SystemAdmin> findByUsername(String username) { return admins.findByUsername(username); }
    public Optional<SystemAdmin> findById(Long id) { return admins.findById(id); }
    public SystemAdmin provision(String username, String password, String fullName) {
        if (username == null || !username.matches("[A-Za-z][A-Za-z0-9_]{0,99}") || password == null
                || password.isBlank() || password.getBytes(StandardCharsets.UTF_8).length > 72
                || fullName == null || fullName.isBlank() || fullName.length() > 255) {
            throw new IllegalArgumentException("Invalid superadmin provisioning inputs");
        }
        if (admins.findByUsername(username).isPresent()) throw new IllegalArgumentException("Superadmin username already exists");
        if (staff.findByUsername(username).isPresent()) throw new IllegalArgumentException("Username is already assigned to authority staff");
        return admins.save(new SystemAdmin(username, encoder.encode(password), fullName));
    }
}

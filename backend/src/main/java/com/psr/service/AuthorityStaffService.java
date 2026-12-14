package com.psr.service;

import com.psr.entity.AuthorityStaff;
import com.psr.repository.AuthorityStaffRepository;
import com.psr.repository.SystemAdminRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Service for authority staff management.
 * Staff accounts are provisioned privately; there is no public registration endpoint.
 */
@Service
public class AuthorityStaffService {
    private final AuthorityStaffRepository authorityStaffRepository;
    private final PasswordEncoder passwordEncoder;
    private final SystemAdminRepository systemAdminRepository;

    public AuthorityStaffService(AuthorityStaffRepository authorityStaffRepository, SystemAdminRepository systemAdminRepository,
            PasswordEncoder passwordEncoder) {
        this.authorityStaffRepository = authorityStaffRepository;
        this.systemAdminRepository = systemAdminRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Find a staff member by username.
     */
    public Optional<AuthorityStaff> findByUsername(String username) {
        return authorityStaffRepository.findByUsername(username);
    }

    /**
     * Find a staff member by ID.
     */
    public Optional<AuthorityStaff> findById(Long id) {
        return authorityStaffRepository.findById(id);
    }

    /**
     * Create a new staff account with BCrypt-hashed password.
     * This is called only by a private provisioning process, not by user registration.
     * @param username unique username for login
     * @param password plaintext password to be hashed with BCrypt
     * @param fullName optional full name
     * @param authorityId the authority this staff member manages
     * @return the created staff member
     */
    public AuthorityStaff createStaff(String username, String password, String fullName, Long authorityId) {
        if (username == null || !username.matches("[A-Za-z][A-Za-z0-9_]{0,99}")) {
            throw new IllegalArgumentException("Staff username must start with a letter");
        }
        if (authorityStaffRepository.findByUsername(username).isPresent()) {
            throw new IllegalArgumentException("Username is already in use");
        }
        if (systemAdminRepository.findByUsername(username).isPresent()) {
            throw new IllegalArgumentException("Username is already assigned to a superadmin");
        }
        String passwordHash = passwordEncoder.encode(password);
        AuthorityStaff staff = new AuthorityStaff(username, passwordHash, fullName, authorityId);
        return authorityStaffRepository.save(staff);
    }
}

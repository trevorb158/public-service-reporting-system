package com.psr.service;

import com.psr.entity.AuthorityStaff;
import com.psr.repository.AuthorityStaffRepository;
import com.psr.repository.SystemAdminRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for authority staff provisioning.
 */
@SpringBootTest
@ActiveProfiles("test")
public class AuthorityStaffServiceTest {
    @Autowired
    private AuthorityStaffService authorityStaffService;

    @Autowired
    private AuthorityStaffRepository authorityStaffRepository;

    @Autowired
    private SystemAdminRepository systemAdminRepository;

    @Autowired
    private SystemAdminService systemAdminService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    public void cleanup() {
        authorityStaffRepository.deleteAll();
        systemAdminRepository.deleteAll();
    }

    @Test
    public void testCreateStaff() {
        AuthorityStaff staff = authorityStaffService.createStaff("roads_staff_1", "password123", "Roads Manager", 1L);

        assertNotNull(staff.getId());
        assertEquals("roads_staff_1", staff.getUsername());
        assertEquals("Roads Manager", staff.getFullName());
        assertEquals(1L, staff.getAuthorityId());

        // Verify password was hashed, not stored plaintext
        assertNotEquals("password123", staff.getPasswordHash());
        assertTrue(passwordEncoder.matches("password123", staff.getPasswordHash()));
    }

    @Test
    public void testCreateStaffDuplicateUsername() {
        authorityStaffService.createStaff("roads_staff_1", "password123", "Roads Manager", 1L);

        // Attempting to create with same username should throw
        assertThrows(IllegalArgumentException.class, () ->
            authorityStaffService.createStaff("roads_staff_1", "different", "Another Manager", 1L)
        );
    }

    @Test
    public void testFindStaffByUsername() {
        AuthorityStaff created = authorityStaffService.createStaff("roads_staff_1", "password123", "Roads Manager", 1L);
        Optional<AuthorityStaff> found = authorityStaffService.findByUsername("roads_staff_1");

        assertTrue(found.isPresent());
        assertEquals(created.getId(), found.get().getId());
        assertEquals("Roads Manager", found.get().getFullName());
    }

    @Test
    public void testFindStaffByUsernameNotFound() {
        Optional<AuthorityStaff> found = authorityStaffService.findByUsername("nonexistent");
        assertFalse(found.isPresent());
    }

    @Test
    public void testFindStaffById() {
        AuthorityStaff created = authorityStaffService.createStaff("roads_staff_1", "password123", "Roads Manager", 1L);
        Optional<AuthorityStaff> found = authorityStaffService.findById(created.getId());

        assertTrue(found.isPresent());
        assertEquals("roads_staff_1", found.get().getUsername());
        assertEquals(1L, found.get().getAuthorityId());
    }

    @Test
    public void usernamesCannotCollideAcrossStaffAndSuperadminRoles() {
        systemAdminService.provision("shared_name", "private-test-password", "Local administrator");
        assertThrows(IllegalArgumentException.class, () ->
            authorityStaffService.createStaff("shared_name", "another-password", "Staff", 1L));

        authorityStaffService.createStaff("staff_name", "another-password", "Staff", 1L);
        assertThrows(IllegalArgumentException.class, () ->
            systemAdminService.provision("staff_name", "private-test-password", "Local administrator"));
    }
}

package com.psr.service;

import com.psr.entity.Resident;
import com.psr.repository.ResidentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for resident registration and authentication.
 */
@SpringBootTest
@ActiveProfiles("test")
public class ResidentServiceTest {
    @Autowired
    private ResidentService residentService;

    @Autowired
    private ResidentRepository residentRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    public void cleanup() {
        residentRepository.deleteAll();
    }

    @Test
    public void testRegisterResident() {
        Resident resident = residentService.registerResident("+255123456789", "password123", "John Doe");

        assertNotNull(resident.getId());
        assertEquals("+255123456789", resident.getPhoneNumber());
        assertEquals("John Doe", resident.getFullName());

        // Verify password was hashed, not stored plaintext
        assertNotEquals("password123", resident.getPasswordHash());
        assertTrue(passwordEncoder.matches("password123", resident.getPasswordHash()));
    }

    @Test
    public void testRegisterResidentDuplicatePhone() {
        residentService.registerResident("+255123456789", "password123", "John Doe");

        // Attempting to register same phone should throw
        assertThrows(IllegalArgumentException.class, () ->
            residentService.registerResident("+255123456789", "different", "Jane Doe")
        );
    }

    @Test
    public void testFindResidentByPhoneNumber() {
        Resident created = residentService.registerResident("+255123456789", "password123", "John Doe");
        Optional<Resident> found = residentService.findByPhoneNumber("+255123456789");

        assertTrue(found.isPresent());
        assertEquals(created.getId(), found.get().getId());
        assertEquals("John Doe", found.get().getFullName());
    }

    @Test
    public void testFindResidentByPhoneNumberNotFound() {
        Optional<Resident> found = residentService.findByPhoneNumber("+255999999999");
        assertFalse(found.isPresent());
    }

    @Test
    public void testFindResidentById() {
        Resident created = residentService.registerResident("+255123456789", "password123", "John Doe");
        Optional<Resident> found = residentService.findById(created.getId());

        assertTrue(found.isPresent());
        assertEquals("+255123456789", found.get().getPhoneNumber());
    }
}

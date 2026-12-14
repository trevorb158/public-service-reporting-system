package com.psr.service;

import com.psr.entity.Resident;
import com.psr.repository.ResidentRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Service for resident authentication and registration.
 */
@Service
public class ResidentService {
    private final ResidentRepository residentRepository;
    private final PasswordEncoder passwordEncoder;

    public ResidentService(ResidentRepository residentRepository, PasswordEncoder passwordEncoder) {
        this.residentRepository = residentRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Register a new resident.
     * @param phoneNumber unique phone number for login
     * @param password plaintext password to be hashed with BCrypt
     * @param fullName optional full name
     * @return the created resident
     * @throws IllegalArgumentException if phone number is already registered
     */
    public Resident registerResident(String phoneNumber, String password, String fullName) {
        if (residentRepository.findByPhoneNumber(phoneNumber).isPresent()) {
            throw new IllegalArgumentException("Phone number is already registered");
        }

        String passwordHash = passwordEncoder.encode(password);
        Resident resident = new Resident(phoneNumber, passwordHash, fullName);
        return residentRepository.save(resident);
    }

    /**
     * Find a resident by phone number.
     */
    public Optional<Resident> findByPhoneNumber(String phoneNumber) {
        return residentRepository.findByPhoneNumber(phoneNumber);
    }

    /**
     * Find a resident by ID.
     */
    public Optional<Resident> findById(Long id) {
        return residentRepository.findById(id);
    }
}

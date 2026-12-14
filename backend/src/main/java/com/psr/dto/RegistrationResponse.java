package com.psr.dto;

/**
 * Response DTO for successful registration.
 */
public class RegistrationResponse {
    private Long id;
    private String phoneNumber;
    private String fullName;
    private String message;

    public RegistrationResponse() {
    }

    public RegistrationResponse(Long id, String phoneNumber, String fullName, String message) {
        this.id = id;
        this.phoneNumber = phoneNumber;
        this.fullName = fullName;
        this.message = message;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}

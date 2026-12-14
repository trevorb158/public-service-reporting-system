package com.psr.dto;

/**
 * Request DTO for resident registration.
 */
public class ResidentRegistrationRequest {
    private String phoneNumber;
    private String password;
    private String fullName;

    public ResidentRegistrationRequest() {
    }

    public ResidentRegistrationRequest(String phoneNumber, String password, String fullName) {
        this.phoneNumber = phoneNumber;
        this.password = password;
        this.fullName = fullName;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }
}

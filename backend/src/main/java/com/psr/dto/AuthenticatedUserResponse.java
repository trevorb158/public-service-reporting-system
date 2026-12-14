package com.psr.dto;

/**
 * Response DTO for successful login and whoami endpoint.
 */
public class AuthenticatedUserResponse {
    private Long id;
    private String username;  // phone number for residents, username for staff
    private String fullName;
    private String role;      // ROLE_RESIDENT or ROLE_AUTHORITY_STAFF
    private Long authorityId;  // non-null for staff; null for residents

    public AuthenticatedUserResponse() {
    }

    public AuthenticatedUserResponse(Long id, String username, String fullName, String role, Long authorityId) {
        this.id = id;
        this.username = username;
        this.fullName = fullName;
        this.role = role;
        this.authorityId = authorityId;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public Long getAuthorityId() {
        return authorityId;
    }

    public void setAuthorityId(Long authorityId) {
        this.authorityId = authorityId;
    }
}

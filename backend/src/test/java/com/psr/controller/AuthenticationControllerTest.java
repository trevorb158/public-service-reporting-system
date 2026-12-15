package com.psr.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.psr.dto.LoginRequest;
import com.psr.dto.ResidentRegistrationRequest;
import com.psr.repository.ResidentRepository;
import com.psr.repository.AuthorityStaffRepository;
import com.psr.service.ResidentService;
import com.psr.service.AuthorityStaffService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for authentication endpoints via MockMvc.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class AuthenticationControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ResidentService residentService;

    @Autowired
    private ResidentRepository residentRepository;

    @Autowired
    private AuthorityStaffRepository staffRepository;

    @Autowired
    private AuthorityStaffService staffService;

    @BeforeEach
    public void cleanup() {
        residentRepository.deleteAll();
        staffRepository.deleteAll();
    }

    @Test
    public void testHealthEndpointIsPublic() throws Exception {
        mockMvc.perform(get("/api/health"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("OK"));
    }

    @Test
    public void testRegisterResident() throws Exception {
        ResidentRegistrationRequest request = new ResidentRegistrationRequest(
            "+255123456789",
            "password123",
            "John Doe"
        );

        mockMvc.perform(post("/api/auth/register").with(validCsrf())

            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.phoneNumber").value("+255123456789"))
            .andExpect(jsonPath("$.fullName").value("John Doe"))
            .andExpect(jsonPath("$.message").value(containsString("successful")));
    }

    @Test
    public void testRegisterResidentMissingPhoneNumber() throws Exception {
        ResidentRegistrationRequest request = new ResidentRegistrationRequest(null, "password123", "John Doe");

        mockMvc.perform(post("/api/auth/register").with(validCsrf())

            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    public void testRegisterResidentMissingPassword() throws Exception {
        ResidentRegistrationRequest request = new ResidentRegistrationRequest("+255123456789", null, "John Doe");

        mockMvc.perform(post("/api/auth/register").with(validCsrf())

            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    public void testRegisterResidentDuplicate() throws Exception {
        // Register first time
        ResidentRegistrationRequest request = new ResidentRegistrationRequest(
            "+255123456789",
            "password123",
            "John Doe"
        );

        mockMvc.perform(post("/api/auth/register").with(validCsrf())

            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated());

        // Try to register again with same phone
        mockMvc.perform(post("/api/auth/register").with(validCsrf())

            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    public void testLoginResident() throws Exception {
        // Register resident
        residentService.registerResident("+255123456789", "password123", "John Doe");

        // Login
        LoginRequest loginRequest = new LoginRequest("+255123456789", "password123");
        mockMvc.perform(post("/api/auth/login").with(validCsrf())

            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(loginRequest)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.role").value("ROLE_RESIDENT"))
            .andExpect(jsonPath("$.username").value("+255123456789"))
            .andExpect(jsonPath("$.fullName").value("John Doe"));
    }

    @Test
    public void testLoginInvalidPassword() throws Exception {
        // Register resident
        residentService.registerResident("+255123456789", "password123", "John Doe");

        // Try to login with wrong password
        LoginRequest loginRequest = new LoginRequest("+255123456789", "wrongpassword");
        mockMvc.perform(post("/api/auth/login").with(validCsrf())

            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(loginRequest)))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.status").value(401))
            .andExpect(jsonPath("$.message").value("Invalid username or password"));
    }

    @Test
    public void testLoginNonexistentUser() throws Exception {
        // Try to login with nonexistent phone
        LoginRequest loginRequest = new LoginRequest("+255999999999", "password123");
        mockMvc.perform(post("/api/auth/login").with(validCsrf())

            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(loginRequest)))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.status").value(401))
            .andExpect(jsonPath("$.message").value("Invalid username or password"));
    }

    @Test
    public void testWhoamiWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/api/auth/whoami"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    public void testWhoamiAfterLogin() throws Exception {
        // Register resident
        residentService.registerResident("+255123456789", "password123", "John Doe");

        // Create a fresh session for login
        MockHttpSession session = new MockHttpSession();

        // Perform login request - this should store authentication in the session
        mockMvc.perform(post("/api/auth/login").with(validCsrf())
            .session(session)
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(new LoginRequest("+255123456789", "password123"))))
            .andExpect(status().isOk());

        // Try whoami with same session - authentication should be restored from session
        mockMvc.perform(get("/api/auth/whoami")
            .session(session))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.role").value("ROLE_RESIDENT"))
            .andExpect(jsonPath("$.username").value("+255123456789"));
    }

    @Test
    public void testLogout() throws Exception {
        // Register resident
        residentService.registerResident("+255123456789", "password123", "John Doe");

        MockHttpSession session = new MockHttpSession();

        // Login
        mockMvc.perform(post("/api/auth/login").with(validCsrf())
            .session(session)
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(new LoginRequest("+255123456789", "password123"))))
            .andExpect(status().isOk());

        // Logout using the same session
        mockMvc.perform(post("/api/auth/logout").with(validCsrf())
            .session(session))
            .andExpect(status().isNoContent());

        org.junit.jupiter.api.Assertions.assertTrue(session.isInvalid());
        mockMvc.perform(get("/api/auth/whoami"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    public void csrfCookieFlowAndSessionRotation() throws Exception {
        residentService.registerResident("+255123456789", "password123", "John Doe");
        MockHttpSession session = new MockHttpSession();
        String oldSessionId = session.getId();
        Cookie token = mockMvc.perform(get("/api/auth/csrf").session(session))
            .andExpect(status().isNoContent()).andReturn().getResponse().getCookie("XSRF-TOKEN");
        org.junit.jupiter.api.Assertions.assertNotNull(token);
        org.junit.jupiter.api.Assertions.assertFalse(token.isHttpOnly());

        String body = objectMapper.writeValueAsString(new LoginRequest("+255123456789", "password123"));
        mockMvc.perform(post("/api/auth/login").session(session)
                .cookie(token).contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/auth/login").session(session)
                .cookie(token).header("X-XSRF-TOKEN", "invalid")
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/auth/login").session(session)
                .cookie(token).header("X-XSRF-TOKEN", token.getValue())
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isOk());
        org.junit.jupiter.api.Assertions.assertNotEquals(oldSessionId, session.getId());

        mockMvc.perform(post("/api/auth/logout").session(session))
            .andExpect(status().isForbidden());
        Cookie freshToken = mockMvc.perform(get("/api/auth/csrf").session(session))
            .andReturn().getResponse().getCookie("XSRF-TOKEN");
        org.junit.jupiter.api.Assertions.assertNotNull(freshToken);
        mockMvc.perform(post("/api/auth/logout").session(session)
                .cookie(freshToken).header("X-XSRF-TOKEN", freshToken.getValue()))
            .andExpect(status().isNoContent());
    }

    @Test
    public void residentSessionsAreIndependent() throws Exception {
        residentService.registerResident("+255111111111", "password123", "Resident");
        MockHttpSession first = new MockHttpSession();
        MockHttpSession second = new MockHttpSession();
        login(first, "+255111111111");
        login(second, "+255111111111");
        mockMvc.perform(get("/api/auth/whoami").session(first))
            .andExpect(status().isOk()).andExpect(jsonPath("$.username").value("+255111111111"));
        mockMvc.perform(get("/api/auth/whoami").session(second))
            .andExpect(status().isOk()).andExpect(jsonPath("$.username").value("+255111111111"));
        mockMvc.perform(post("/api/auth/logout").session(first).with(validCsrf()))
            .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/auth/whoami").session(second))
            .andExpect(status().isOk()).andExpect(jsonPath("$.username").value("+255111111111"));
    }

    @Test
    public void staffCanLoginAndPublicRegistrationCannotCreateStaff() throws Exception {
        staffService.createStaff("roads_staff_1", "password123", "Staff", 1L);
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/api/auth/login").with(validCsrf()).session(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new LoginRequest("roads_staff_1", "password123"))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("ROLE_AUTHORITY_STAFF"))
            .andExpect(jsonPath("$.authorityId").value(1));
        mockMvc.perform(get("/api/auth/whoami").session(session))
            .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("ROLE_AUTHORITY_STAFF"));
        mockMvc.perform(post("/api/auth/register").with(validCsrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"phoneNumber\":\"roads_staff_1\",\"password\":\"test\",\"role\":\"ROLE_AUTHORITY_STAFF\"}"))
            .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/auth/staff").with(validCsrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/auth/register").with(validCsrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"phoneNumber\":\"+255333333333\",\"password\":\"test-value\",\"role\":\"ROLE_AUTHORITY_STAFF\",\"authorityId\":1}"))
            .andExpect(status().isCreated());
        MockHttpSession residentSession = new MockHttpSession();
        mockMvc.perform(post("/api/auth/login").with(validCsrf()).session(residentSession)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new LoginRequest("+255333333333", "test-value"))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("ROLE_RESIDENT"))
            .andExpect(jsonPath("$.authorityId").doesNotExist());
        mockMvc.perform(get("/api/auth/me").session(residentSession))
            .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("ROLE_RESIDENT"));
    }

    @Test
    public void roleSpecificApiPathsRejectTheOtherRole() throws Exception {
        residentService.registerResident("+255111111111", "password123", "Resident");
        staffService.createStaff("roads_staff_1", "password123", "Staff", 1L);
        MockHttpSession residentSession = new MockHttpSession();
        MockHttpSession staffSession = new MockHttpSession();
        login(residentSession, "+255111111111");
        login(staffSession, "roads_staff_1");

        // The namespace rules return 403 for a signed-in user with the wrong role.
        mockMvc.perform(get("/api/authority/reports").session(residentSession))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/authority/reports/0123456789abcdef0123456789abcdef/history")
                .session(residentSession))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/resident/reports").session(staffSession))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/resident/reports/0123456789abcdef0123456789abcdef/history")
                .session(staffSession))
            .andExpect(status().isForbidden());

        // A resident passes the security filter, but the collection supports POST rather than GET.
        mockMvc.perform(get("/api/resident/reports").session(residentSession))
            .andExpect(status().isMethodNotAllowed());
        // A staff member can reach the authority queue; the test database starts empty.
        mockMvc.perform(get("/api/authority/reports").session(staffSession))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content").isEmpty());
        mockMvc.perform(get("/api/resident/reports/0123456789abcdef0123456789abcdef/history")
                .session(residentSession))
            .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/authority/reports/0123456789abcdef0123456789abcdef/history")
                .session(staffSession))
            .andExpect(status().isNotFound());
    }

    @Test
    public void methodSecurityRejectsAnUnknownRole() throws Exception {
        mockMvc.perform(get("/api/auth/me").with(user("guest").roles("GUEST")))
            .andExpect(status().isForbidden());
    }

    @Test
    public void photoLocationRequiresResidentAndCsrf() throws Exception {
        var bytes = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(3, 2,
            java.awt.image.BufferedImage.TYPE_INT_RGB), "png", bytes);
        var photo = new org.springframework.mock.web.MockMultipartFile(
            "photo", "plain.png", "image/png", bytes.toByteArray());
        residentService.registerResident("+255711111111", "password123", "Test resident");
        var session = new MockHttpSession();
        login(session, "+255711111111");
        mockMvc.perform(multipart("/api/resident/reports/photo-location").file(photo)
                .with(user("staff").roles("AUTHORITY_STAFF")).with(validCsrf()))
            .andExpect(status().isForbidden());
        mockMvc.perform(multipart("/api/resident/reports/photo-location").file(photo).session(session))
            .andExpect(status().isForbidden());
        mockMvc.perform(multipart("/api/resident/reports/photo-location").file(photo)
                .session(session).with(validCsrf()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.latitude").doesNotExist())
            .andExpect(jsonPath("$.longitude").doesNotExist());
    }

    @Test
    public void passwordChangeRevokesOtherSessions() throws Exception {
        residentService.registerResident("+255722222222", "password123", "Test resident");
        var first = new MockHttpSession();
        var second = new MockHttpSession();
        login(first, "+255722222222");
        login(second, "+255722222222");
        mockMvc.perform(post("/api/auth/password").session(first).with(validCsrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"currentPassword\":\"password123\",\"newPassword\":\"replacement123\"}"))
            .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/auth/me").session(second)).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/auth/login").with(validCsrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"+255722222222\",\"password\":\"replacement123\"}"))
            .andExpect(status().isOk());
    }

    @Autowired private com.psr.service.AccountSecurityService accountSecurity;

    @Test
    public void deactivationRevokesStaffSessionsEvenAfterReactivation() throws Exception {
        var staff = staffService.createStaff("test_security_staff", "password123", "Test officer", 1L);
        var session = new MockHttpSession();
        login(session, "test_security_staff");
        accountSecurity.setStaffActive(staff.getId(), false);
        accountSecurity.setStaffActive(staff.getId(), true);
        mockMvc.perform(get("/api/auth/me").session(session)).andExpect(status().isUnauthorized());
        var fresh = new MockHttpSession();
        login(fresh, "test_security_staff");
        accountSecurity.setStaffActive(staff.getId(), false);
        mockMvc.perform(get("/api/auth/me").session(fresh)).andExpect(status().isUnauthorized());
    }

    @Test
    public void recoveryCodeCanBeUsedOnlyOnce() throws Exception {
        residentService.registerResident("+255733333333", "password123", "Test resident");
        var session = new MockHttpSession();
        login(session, "+255733333333");
        String response = mockMvc.perform(post("/api/auth/recovery-code").session(session).with(validCsrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"password\":\"password123\"}"))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String code = objectMapper.readTree(response).get("code").asText();
        String body = objectMapper.writeValueAsString(java.util.Map.of(
            "username", "+255733333333", "code", code, "newPassword", "replacement123"));
        mockMvc.perform(post("/api/auth/recover").with(validCsrf())
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isNoContent());
        mockMvc.perform(post("/api/auth/recover").with(validCsrf())
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/auth/me").session(session)).andExpect(status().isUnauthorized());
    }

    private void login(MockHttpSession session, String username) throws Exception {
        mockMvc.perform(post("/api/auth/login").session(session).with(validCsrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new LoginRequest(username, "password123"))))
            .andExpect(status().isOk());
    }

    private RequestPostProcessor validCsrf() {
        return request -> {
            CsrfToken token = new CookieCsrfTokenRepository().generateToken(request);
            request.setCookies(new Cookie("XSRF-TOKEN", token.getToken()));
            request.addHeader("X-XSRF-TOKEN", token.getToken());
            return request;
        };
    }
}

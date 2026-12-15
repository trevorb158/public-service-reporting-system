package com.psr.controller;

import com.psr.dto.AuthenticatedUserResponse;
import com.psr.dto.ErrorResponse;
import com.psr.dto.LoginRequest;
import com.psr.dto.RegistrationResponse;
import com.psr.dto.ResidentRegistrationRequest;
import com.psr.entity.AuthorityStaff;
import com.psr.entity.Resident;
import com.psr.service.AuthorityStaffService;
import com.psr.service.AccountSecurityService;
import com.psr.service.AccountRecoveryService;
import com.psr.security.LoginThrottle;
import com.psr.security.SessionAccountFilter;
import com.psr.service.ResidentService;
import com.psr.service.SystemAdminService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;
import org.springframework.security.access.prepost.PreAuthorize;

/**
 * Authentication endpoints for resident registration, login, logout, and user info.
 */
@RestController
@RequestMapping("/api/auth")
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class AuthenticationController {
    private final AccountSecurityService accounts;
    private final LoginThrottle throttle;
    private final AccountRecoveryService recovery;
    private final ResidentService residentService;
    private final AuthorityStaffService authorityStaffService;
    private final SystemAdminService systemAdminService;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository contextRepository;
    private final ChangeSessionIdAuthenticationStrategy sessionStrategy;
    private final CsrfAuthenticationStrategy csrfStrategy;

    public AuthenticationController(
            ResidentService residentService,
            AuthorityStaffService authorityStaffService,
            SystemAdminService systemAdminService,
            AuthenticationManager authenticationManager,
            SecurityContextRepository contextRepository,
            ChangeSessionIdAuthenticationStrategy sessionStrategy,
            CsrfAuthenticationStrategy csrfStrategy, AccountSecurityService accounts, LoginThrottle throttle, AccountRecoveryService recovery) {
        this.accounts = accounts;
        this.throttle = throttle;
        this.recovery = recovery;
        this.residentService = residentService;
        this.authorityStaffService = authorityStaffService;
        this.systemAdminService = systemAdminService;
        this.authenticationManager = authenticationManager;
        this.contextRepository = contextRepository;
        this.sessionStrategy = sessionStrategy;
        this.csrfStrategy = csrfStrategy;
    }

    @GetMapping("/csrf")
    public ResponseEntity<Void> csrf(CsrfToken token) {
        token.getToken();
        return ResponseEntity.noContent().build();
    }

    /**
     * Register a new resident.
     * Public endpoint: anyone can self-register as a resident.
     */
    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody ResidentRegistrationRequest request) {
        try {
            if (request.getPhoneNumber() == null || request.getPhoneNumber().length() > 20
                    || !request.getPhoneNumber().matches("\\+?[0-9]+")) {
                return ResponseEntity.badRequest().body(
                    new ErrorResponse("Phone number must contain digits and an optional leading +", 400)
                );
            }
            if (request.getPassword() == null || request.getPassword().isBlank()) {
                return ResponseEntity.badRequest().body(
                    new ErrorResponse("Password is required", 400)
                );
            }
            if (request.getPassword().getBytes(StandardCharsets.UTF_8).length > 72
                    || (request.getFullName() != null && request.getFullName().length() > 255)) {
                return ResponseEntity.badRequest().body(new ErrorResponse("Input is too long", 400));
            }

            Resident resident = residentService.registerResident(
                request.getPhoneNumber(),
                request.getPassword(),
                request.getFullName()
            );

            RegistrationResponse response = new RegistrationResponse(
                resident.getId(),
                resident.getPhoneNumber(),
                resident.getFullName(),
                "Registration successful. Please log in."
            );
            return ResponseEntity.status(HttpStatus.CREATED).body(response);

        } catch (IllegalArgumentException e) {
            // Keep the error body generic; the 409 status still identifies a conflict.
            return ResponseEntity.status(HttpStatus.CONFLICT).body(
                new ErrorResponse("Registration failed", 409)
            );
        }
    }

    /**
     * Login endpoint (residents or staff).
     * Public endpoint. Accepts username (phone for residents, username for staff) and password.
     * On success, Spring Security creates an HTTP session.
     */
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request,
            HttpServletRequest servletRequest, HttpServletResponse servletResponse) {
        String address = servletRequest.getRemoteAddr();
        String username = request == null ? null : request.getUsername();
        if (throttle.blocked(address, username)) {
            return ResponseEntity.status(429).header("Retry-After", "300")
                .body(new ErrorResponse("Too many sign-in attempts. Try again later.", 429));
        }
        try {
            if (request == null) return ResponseEntity.badRequest().body(new ErrorResponse("Invalid login request", 400));
            if (request.getUsername() == null || request.getUsername().isBlank()) {
                return ResponseEntity.badRequest().body(
                    new ErrorResponse("Username/phone is required", 400)
                );
            }
            if (request.getPassword() == null || request.getPassword().isBlank()) {
                return ResponseEntity.badRequest().body(
                    new ErrorResponse("Password is required", 400)
                );
            }

            if (request.getPassword().getBytes(StandardCharsets.UTF_8).length > 72) {
                throttle.failed(address, username);
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                    new ErrorResponse("Invalid username or password", 401));
            }

            // Attempt authentication via Spring Security
            UsernamePasswordAuthenticationToken authToken =
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword());
            Authentication authentication = authenticationManager.authenticate(authToken);

            throttle.succeeded(address, username);

            // Determine user type and return appropriate response
            String principal = authentication.getName();
            String role = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .findFirst()
                .orElse("UNKNOWN");

            AuthenticatedUserResponse response;
            if ("ROLE_RESIDENT".equals(role)) {
                // Extract resident ID from principal: "RESIDENT_<id>"
                Long residentId = Long.parseLong(principal.substring(9));
                Optional<Resident> resident = residentService.findById(residentId);
                if (resident.isPresent()) {
                    Resident r = resident.get();
                    response = new AuthenticatedUserResponse(
                        r.getId(),
                        r.getPhoneNumber(),
                        r.getFullName(),
                        role,
                        null
                    );
                    saveAuthentication(authentication, servletRequest, servletResponse);
                    return ResponseEntity.ok(response);
                }
            } else if ("ROLE_AUTHORITY_STAFF".equals(role)) {
                // Extract staff ID and authority ID from principal: "STAFF_<id>_AUTH_<authorityId>"
                String[] parts = principal.substring(6).split("_AUTH_");
                Long staffId = Long.parseLong(parts[0]);
                Long authorityId = Long.parseLong(parts[1]);
                Optional<AuthorityStaff> staff = authorityStaffService.findById(staffId);
                if (staff.isPresent()) {
                    AuthorityStaff s = staff.get();
                    response = new AuthenticatedUserResponse(
                        s.getId(),
                        s.getUsername(),
                        s.getFullName(),
                        role,
                        authorityId
                    );
                    saveAuthentication(authentication, servletRequest, servletResponse);
                    return ResponseEntity.ok(response);
                }
            } else if ("ROLE_SUPERADMIN".equals(role)) {
                Long adminId = Long.parseLong(principal.substring("ADMIN_".length()));
                var account = systemAdminService.findById(adminId);
                if (account.isPresent()) {
                    var admin = account.get();
                    response = new AuthenticatedUserResponse(admin.getId(), admin.getUsername(), admin.getFullName(), role, null);
                    saveAuthentication(authentication, servletRequest, servletResponse);
                    return ResponseEntity.ok(response);
                }
            }

            // Fallback: should not reach here
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
                new ErrorResponse("Authentication error", 500)
            );

        } catch (BadCredentialsException e) {
            throttle.failed(address, username);
            // Generic message: do not reveal whether account exists or password is wrong
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                new ErrorResponse("Invalid username or password", 401)
            );
        }
    }

    @PostMapping("/password")
    @PreAuthorize("hasAnyRole('RESIDENT', 'AUTHORITY_STAFF', 'SUPERADMIN')")
    public ResponseEntity<?> changePassword(@RequestBody PasswordChange request, Authentication authentication,
            HttpServletRequest servletRequest) {
        try {
            if (request == null) throw new IllegalArgumentException("Password fields are required.");
            accounts.changePassword(authentication.getName(), request.currentPassword(), request.newPassword());
            var session = servletRequest.getSession(false);
            if (session != null) session.invalidate();
            SecurityContextHolder.clearContext();
            return ResponseEntity.noContent().build();
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest().body(new ErrorResponse(exception.getMessage(), 400));
        }
    }

    @PostMapping("/recovery-code")
    @PreAuthorize("hasAnyRole('RESIDENT', 'AUTHORITY_STAFF', 'SUPERADMIN')")
    public ResponseEntity<?> issueRecoveryCode(@RequestBody RecoveryIssue request, Authentication authentication) {
        try {
            String code = recovery.issue(authentication.getName(), request == null ? null : request.password());
            return ResponseEntity.ok().cacheControl(org.springframework.http.CacheControl.noStore())
                .body(java.util.Map.of("code", code));
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest().body(new ErrorResponse(exception.getMessage(), 400));
        }
    }

    @PostMapping("/recover")
    public ResponseEntity<?> recover(@RequestBody RecoveryRequest request, HttpServletRequest servletRequest) {
        String address = "recovery:" + servletRequest.getRemoteAddr();
        String username = request == null ? null : request.username();
        if (throttle.blocked(address, username)) return ResponseEntity.status(429).header("Retry-After", "300")
            .body(new ErrorResponse("Too many sign-in attempts. Try again later.", 429));
        try {
            if (request != null && recovery.recover(username, request.code(), request.newPassword())) {
                throttle.succeeded(address, username);
                return ResponseEntity.noContent().build();
            }
        } catch (IllegalArgumentException ignored) { /* Return the same failure for invalid recovery input. */ }
        throttle.failed(address, username);
        return ResponseEntity.badRequest().body(new ErrorResponse("Recovery could not be completed.", 400));
    }

    public record RecoveryIssue(String password) { }
    public record RecoveryRequest(String username, String code, String newPassword) { }
    public record PasswordChange(String currentPassword, String newPassword) { }

    private void saveAuthentication(Authentication authentication, HttpServletRequest request,
            HttpServletResponse response) {
        sessionStrategy.onAuthentication(authentication, request, response);
        csrfStrategy.onAuthentication(authentication, request, response);
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        contextRepository.saveContext(context, request, response);
        String fingerprint = accounts.fingerprint(authentication.getName()).orElseThrow();
        request.getSession().setAttribute(SessionAccountFilter.FINGERPRINT, fingerprint);
    }

    /**
     * Get information about the currently authenticated user.
     * Requires authentication.
     */
    @GetMapping({"/me", "/whoami"})
    @PreAuthorize("hasAnyRole('RESIDENT', 'AUTHORITY_STAFF', 'SUPERADMIN')")
    public ResponseEntity<?> whoami() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                new ErrorResponse("Not authenticated", 401)
            );
        }

        String principal = authentication.getName();
        String role = authentication.getAuthorities().stream()
            .map(GrantedAuthority::getAuthority)
            .findFirst()
            .orElse("UNKNOWN");

        if ("ROLE_RESIDENT".equals(role)) {
            Long residentId = Long.parseLong(principal.substring(9));
            Optional<Resident> resident = residentService.findById(residentId);
            if (resident.isPresent()) {
                Resident r = resident.get();
                return ResponseEntity.ok(new AuthenticatedUserResponse(
                    r.getId(), r.getPhoneNumber(), r.getFullName(), role, null
                ));
            }
        } else if ("ROLE_AUTHORITY_STAFF".equals(role)) {
            String[] parts = principal.substring(6).split("_AUTH_");
            Long staffId = Long.parseLong(parts[0]);
            Long authorityId = Long.parseLong(parts[1]);
            Optional<AuthorityStaff> staff = authorityStaffService.findById(staffId);
            if (staff.isPresent()) {
                AuthorityStaff s = staff.get();
                return ResponseEntity.ok(new AuthenticatedUserResponse(
                    s.getId(), s.getUsername(), s.getFullName(), role, authorityId
                ));
            }
        } else if ("ROLE_SUPERADMIN".equals(role)) {
            Long adminId = Long.parseLong(principal.substring("ADMIN_".length()));
            var account = systemAdminService.findById(adminId);
            if (account.isPresent()) {
                var admin = account.get();
                return ResponseEntity.ok(new AuthenticatedUserResponse(admin.getId(), admin.getUsername(), admin.getFullName(), role, null));
            }
        }
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
            new ErrorResponse("Could not determine user identity", 500)
        );
    }
}

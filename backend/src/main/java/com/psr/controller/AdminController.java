package com.psr.controller;

import com.psr.dto.ErrorResponse;
import com.psr.entity.AuthorityStaff;
import com.psr.service.AuthorityStaffService;
import com.psr.service.AccountSecurityService;
import com.psr.service.AdminAuditService;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('SUPERADMIN')")
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class AdminController {
    private final JdbcTemplate jdbc;
    private final AuthorityStaffService staffService;
    private final AccountSecurityService accounts;
    private final AdminAuditService audit;
    public AdminController(JdbcTemplate jdbc, AuthorityStaffService staffService, AccountSecurityService accounts, AdminAuditService audit) {
        this.jdbc = jdbc; this.staffService = staffService; this.accounts = accounts; this.audit = audit;
    }

    @GetMapping("/audit")
    public List<AdminAuditService.Entry> audit() { return audit.recent(); }

    @GetMapping("/authorities")
    public List<AuthoritySummary> authorities() {
        return jdbc.query("SELECT id, code, name, service_category FROM authority ORDER BY name",
            (rs, row) -> new AuthoritySummary(rs.getLong("id"), rs.getString("code"), rs.getString("name"), rs.getString("service_category")));
    }

    @GetMapping("/staff")
    public List<StaffSummary> staff() {
        return jdbc.query("SELECT s.id, s.username, s.full_name, s.authority_id, a.name AS authority_name, s.active "
                + "FROM authority_staff s JOIN authority a ON a.id = s.authority_id ORDER BY a.name, s.username",
            (rs, row) -> new StaffSummary(rs.getLong("id"), rs.getString("username"), rs.getString("full_name"),
                rs.getLong("authority_id"), rs.getString("authority_name"), rs.getBoolean("active")));
    }

    @PostMapping("/staff")
    @Transactional
    public ResponseEntity<StaffSummary> createStaff(@RequestBody CreateStaffRequest request, Authentication actor) {
        if (request == null || request.authorityId() == null || request.password() == null
                || request.password().isBlank() || request.password().getBytes(StandardCharsets.UTF_8).length > 72
                || request.fullName() == null || request.fullName().isBlank() || request.fullName().length() > 255) {
            throw new AdminRequestException("Provide a name, authority, and password of at most 72 UTF-8 bytes.");
        }
        Integer found = jdbc.queryForObject("SELECT COUNT(*) FROM authority WHERE id = ?", Integer.class, request.authorityId());
        if (found == null || found != 1) throw new AdminRequestException("Choose an existing service authority.");
        AuthorityStaff staff = staffService.createStaff(request.username(), request.password(), request.fullName(), request.authorityId());
        audit.record(actor, "STAFF_CREATED", staff.getId());
        String authorityName = jdbc.queryForObject("SELECT name FROM authority WHERE id = ?", String.class, request.authorityId());
        return ResponseEntity.status(HttpStatus.CREATED).body(
            new StaffSummary(staff.getId(), staff.getUsername(), staff.getFullName(), staff.getAuthorityId(), authorityName, true));
    }

    @org.springframework.web.bind.annotation.PatchMapping("/staff/{id}/active")
    @Transactional
    public ResponseEntity<Void> setActive(@org.springframework.web.bind.annotation.PathVariable Long id,
            @org.springframework.web.bind.annotation.RequestParam boolean active, Authentication actor) {
        accounts.setStaffActive(id, active);
        audit.record(actor, active ? "STAFF_REACTIVATED" : "STAFF_DEACTIVATED", id);
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(AdminRequestException.class)
    public ResponseEntity<ErrorResponse> requestError(AdminRequestException exception) {
        return ResponseEntity.badRequest().body(new ErrorResponse(exception.getMessage(), 400));
    }
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> conflict(IllegalArgumentException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ErrorResponse(exception.getMessage(), 409));
    }

    public record AuthoritySummary(Long id, String code, String name, String serviceCategory) { }
    public record StaffSummary(Long id, String username, String fullName, Long authorityId, String authorityName, boolean active) { }
    public record CreateStaffRequest(String username, String password, String fullName, Long authorityId) { }
    public static class AdminRequestException extends RuntimeException { public AdminRequestException(String message) { super(message); } }
}

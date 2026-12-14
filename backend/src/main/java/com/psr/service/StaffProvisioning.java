package com.psr.service;

import com.psr.PublicServiceReportingApplication;
import com.psr.entity.AuthorityStaff;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

/** Explicit local setup command, not an HTTP endpoint. */
public final class StaffProvisioning {
    private StaffProvisioning() {
    }

    public static void run() {
        String username = required("PSR_STAFF_USERNAME");
        String password = required("PSR_STAFF_PASSWORD");
        String fullName = required("PSR_STAFF_FULL_NAME");
        String authorityText = required("PSR_STAFF_AUTHORITY_ID");
        if (!username.matches("[A-Za-z][A-Za-z0-9_]{0,99}")
                || password.isBlank() || password.getBytes(StandardCharsets.UTF_8).length > 72
                || fullName.isBlank() || fullName.length() > 255) {
            throw new IllegalArgumentException("Invalid staff provisioning inputs");
        }
        long authorityId;
        try {
            authorityId = Long.parseLong(authorityText);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Staff authority ID must be a positive number");
        }
        if (authorityId <= 0) {
            throw new IllegalArgumentException("Staff authority ID must be a positive number");
        }

        SpringApplication app = new SpringApplication(PublicServiceReportingApplication.class);
        app.setWebApplicationType(WebApplicationType.NONE);
        app.addInitializers(context -> {
            String[] profiles = context.getEnvironment().getActiveProfiles();
            if (profiles.length != 1 || !Arrays.asList(profiles).contains("dev")) {
                throw new IllegalStateException("Staff provisioning requires only the dev profile");
            }
        });
        try (ConfigurableApplicationContext context = app.run()) {
            boolean created = provision(context.getBean(JdbcTemplate.class),
                context.getBean(AuthorityStaffService.class), username, password, fullName, authorityId);
            System.out.println(created ? "Staff account created." : "Staff account already exists; no changes made.");
        }
    }

    static boolean provision(JdbcTemplate jdbc, AuthorityStaffService staffService,
            String username, String password, String fullName, long authorityId) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM authority WHERE id = ?", Integer.class, authorityId);
        if (count == null || count != 1) {
            throw new IllegalArgumentException("The selected authority does not exist");
        }
        AuthorityStaff existing = staffService.findByUsername(username).orElse(null);
        if (existing != null) {
            if (!existing.getAuthorityId().equals(authorityId)) {
                throw new IllegalStateException("Existing staff account belongs to a different authority");
            }
            return false;
        }
        staffService.createStaff(username, password, fullName, authorityId);
        return true;
    }

    private static String required(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing required staff provisioning input: " + name);
        }
        return value;
    }
}

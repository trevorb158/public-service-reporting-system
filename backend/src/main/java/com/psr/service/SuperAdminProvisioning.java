package com.psr.service;

import com.psr.PublicServiceReportingApplication;
import java.util.Arrays;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.context.ConfigurableApplicationContext;

/** Local-only account bootstrap; credentials come from environment and are never printed. */
public final class SuperAdminProvisioning {
    private SuperAdminProvisioning() { }
    public static void run() {
        String username = required("PSR_ADMIN_USERNAME");
        String password = required("PSR_ADMIN_PASSWORD");
        String name = required("PSR_ADMIN_FULL_NAME");
        SpringApplication app = new SpringApplication(PublicServiceReportingApplication.class);
        app.setWebApplicationType(WebApplicationType.NONE);
        app.addInitializers(context -> {
            String[] profiles = context.getEnvironment().getActiveProfiles();
            if (profiles.length != 1 || !Arrays.asList(profiles).contains("dev"))
                throw new IllegalStateException("Superadmin provisioning requires only the dev profile");
        });
        try (ConfigurableApplicationContext context = app.run()) {
            context.getBean(SystemAdminService.class).provision(username, password, name);
            System.out.println("Superadmin account created.");
        }
    }
    private static String required(String key) {
        String value = System.getenv(key);
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Missing required input: " + key);
        return value;
    }
}

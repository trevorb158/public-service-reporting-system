package com.psr;

import com.psr.service.StaffProvisioning;
import com.psr.service.SuperAdminProvisioning;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Public Service Reporting System Spring Boot application.
 *
 * This is the entry point for the resident report submission and
 * authority tracking API for Arusha City Council.
 */
@SpringBootApplication
public class PublicServiceReportingApplication {

    public static void main(String[] args) {
        if (args.length == 1 && "--provision-staff".equals(args[0])) {
            StaffProvisioning.run();
            return;
        }
        if (args.length == 1 && "--provision-superadmin".equals(args[0])) {
            SuperAdminProvisioning.run();
            return;
        }
        SpringApplication.run(PublicServiceReportingApplication.class, args);
    }
}

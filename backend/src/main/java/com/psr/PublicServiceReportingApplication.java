package com.psr;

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
        SpringApplication.run(PublicServiceReportingApplication.class, args);
    }
}

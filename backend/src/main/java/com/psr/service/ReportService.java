package com.psr.service;

import com.psr.dto.CreateReportRequest;
import com.psr.dto.ReportPageResponse;
import com.psr.dto.ReportResponse;
import com.psr.entity.Report;
import com.psr.entity.ReportStatusHistory;
import com.psr.repository.ReportRepository;
import com.psr.repository.ReportStatusHistoryRepository;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import org.hibernate.exception.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class ReportService {
    private static final Logger logger = LoggerFactory.getLogger(ReportService.class);
    public static final String DEMO_CONSENT_POLICY_VERSION = "demo-v1";
    private static final String DEMO_PILOT_AREA_CODE = "demo-pilot";
    private static final int MAX_REFERENCE_ATTEMPTS = 3;
    private static final String REFERENCE_CONSTRAINT = "uq_report_public_reference";
    private static final Instant MIN_MYSQL_TIMESTAMP = Instant.parse("1970-01-01T00:00:01Z");
    private static final Instant MAX_MYSQL_TIMESTAMP = Instant.parse("2038-01-19T03:14:07Z");
    private static final Duration MAX_LOCATION_TIME_SKEW = Duration.ofMinutes(5);
    private final SecureRandom random = new SecureRandom();
    private final ReportRepository reportRepository;
    private final ReportStatusHistoryRepository historyRepository;
    private final JdbcTemplate jdbcTemplate;
    private final TransactionTemplate createTransaction;

    public ReportService(ReportRepository reportRepository,
            ReportStatusHistoryRepository historyRepository, JdbcTemplate jdbcTemplate,
            PlatformTransactionManager transactionManager) {
        this.reportRepository = reportRepository;
        this.historyRepository = historyRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.createTransaction = new TransactionTemplate(transactionManager);
        this.createTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Transactional(propagation = Propagation.NEVER)
    public ReportResponse create(Long residentId, CreateReportRequest request) {
        return create(residentId, request, null);
    }

    @Transactional(propagation = Propagation.NEVER)
    public ReportResponse create(Long residentId, CreateReportRequest request, String requestKey) {
        validate(request);
        if (requestKey != null && !requestKey.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")) {
            throw new ReportRequestException(HttpStatus.BAD_REQUEST, "Invalid request key");
        }
        String fingerprint = requestKey == null ? null : fingerprint(request);
        for (int attempt = 1; attempt <= MAX_REFERENCE_ATTEMPTS; attempt++) {
            try {
                return createTransaction.execute(status -> createAttempt(residentId, request, requestKey, fingerprint));
            } catch (DataIntegrityViolationException exception) {
                if (requestKey != null) {
                    var existing = reportRepository.findByResidentIdAndRequestKey(residentId, requestKey);
                    if (existing.isPresent()) return existingResponse(existing.get(), fingerprint);
                }
                throw exception;
            } catch (ReferenceCollisionException exception) {
                logger.warn("Report reference collision on attempt {} of {}", attempt, MAX_REFERENCE_ATTEMPTS);
                if (attempt == MAX_REFERENCE_ATTEMPTS) {
                    throw exception.databaseException;
                }
            }
        }
        throw new IllegalStateException("Report reference retry loop ended unexpectedly");
    }

    private String fingerprint(CreateReportRequest request) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(request.toString().getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) { throw new IllegalStateException(exception); }
    }

    private ReportResponse existingResponse(Report existing, String fingerprint) {
        if (!java.util.Objects.equals(existing.getRequestFingerprint(), fingerprint)) {
            throw new ReportRequestException(HttpStatus.CONFLICT, "Request key was already used for different report data");
        }
        return ReportResponse.from(existing);
    }

    private ReportResponse createAttempt(Long residentId, CreateReportRequest request, String requestKey, String fingerprint) {
        if (requestKey != null) {
            var existing = reportRepository.findByResidentIdAndRequestKey(residentId, requestKey);
            if (existing.isPresent()) return existingResponse(existing.get(), fingerprint);
        }
        String category = request.serviceCategory().trim().toLowerCase(Locale.ROOT);
        List<Long> matches = jdbcTemplate.queryForList(
            "SELECT id FROM authority WHERE service_category = ?", Long.class, category);
        if (matches.size() != 1) {
            throw new ReportRequestException(HttpStatus.CONFLICT,
                "This service category does not have a unique authority destination");
        }

        byte[] referenceBytes = new byte[16];
        random.nextBytes(referenceBytes);
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        LocalDateTime capturedAt = request.locationCapturedAt() == null ? null
            : LocalDateTime.ofInstant(request.locationCapturedAt(), ZoneOffset.UTC);
        Report report = new Report(
            residentId, matches.get(0), category, request.title().trim(), request.description().trim(),
            request.landmark().trim(), request.latitude(), request.longitude(), request.locationSource(),
            request.locationAccuracyM(), capturedAt, HexFormat.of().formatHex(referenceBytes),
            DEMO_CONSENT_POLICY_VERSION, DEMO_PILOT_AREA_CODE, now);
        report.setContactConsent(Boolean.TRUE.equals(request.contactConsent()));
        if (requestKey != null) report.setRequestIdentity(requestKey, fingerprint);
        try {
            report = reportRepository.saveAndFlush(report);
        } catch (DataIntegrityViolationException exception) {
            if (isReferenceCollision(exception)) {
                throw new ReferenceCollisionException(exception);
            }
            throw exception;
        }
        historyRepository.save(new ReportStatusHistory(report.getId(), residentId, now));
        return ReportResponse.from(report);
    }

    private boolean isReferenceCollision(DataIntegrityViolationException exception) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof ConstraintViolationException violation) {
                String name = violation.getConstraintName();
                return violation.getErrorCode() == 1062 && "23000".equals(violation.getSQLState())
                    && (REFERENCE_CONSTRAINT.equals(name)
                        || ("report." + REFERENCE_CONSTRAINT).equals(name)
                        || (name != null && name.endsWith(".report." + REFERENCE_CONSTRAINT)));
            }
        }
        return false;
    }

    private static class ReferenceCollisionException extends RuntimeException {
        private final DataIntegrityViolationException databaseException;

        private ReferenceCollisionException(DataIntegrityViolationException databaseException) {
            super(databaseException);
            this.databaseException = databaseException;
        }
    }

    @Transactional(readOnly = true)
    public ReportPageResponse findMine(Long residentId, int page, int size) {
        if (page < 0 || size < 1 || size > 100 || (long) page * size > Integer.MAX_VALUE) {
            throw new ReportRequestException(HttpStatus.BAD_REQUEST,
                "Page must be non-negative and size must be between 1 and 100");
        }
        Page<Report> reports = reportRepository.findByResidentId(residentId,
            PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id")));
        return new ReportPageResponse(reports.map(ReportResponse::from).getContent(),
            reports.getNumber(), reports.getSize(), reports.getTotalElements(), reports.getTotalPages());
    }

    private void validate(CreateReportRequest request) {
        if (request == null
                || !validText(request.serviceCategory(), 100)
                || !validText(request.title(), 255)
                || !validText(request.landmark(), 255)
                || request.description() == null || request.description().isBlank()
                || request.description().getBytes(StandardCharsets.UTF_8).length > 65535) {
            throw new ReportRequestException(HttpStatus.BAD_REQUEST,
                "Category, title, description and landmark are required and must fit their limits");
        }
        if (!validCoordinate(request.latitude(), 90) || !validCoordinate(request.longitude(), 180)) {
            throw new ReportRequestException(HttpStatus.BAD_REQUEST,
                "Provide valid latitude and longitude with at most eight decimal places");
        }
        if (!"manual_entry".equals(request.locationSource())
                && !"browser_geolocation".equals(request.locationSource())
                && !"photo_metadata".equals(request.locationSource())) {
            throw new ReportRequestException(HttpStatus.BAD_REQUEST, "Invalid location source");
        }
        if (request.locationAccuracyM() != null && request.locationAccuracyM() < 0) {
            throw new ReportRequestException(HttpStatus.BAD_REQUEST, "Location accuracy cannot be negative");
        }
        if (request.locationCapturedAt() != null) {
            Instant capturedAt = request.locationCapturedAt();
            if (capturedAt.isBefore(MIN_MYSQL_TIMESTAMP)
                    || capturedAt.isAfter(MAX_MYSQL_TIMESTAMP)
                    || capturedAt.isAfter(Instant.now().plus(MAX_LOCATION_TIME_SKEW))) {
                throw new ReportRequestException(HttpStatus.BAD_REQUEST,
                    "Location capture time must be a valid recent timestamp");
            }
        }
        if (!Boolean.TRUE.equals(request.locationConfirmed())) {
            throw new ReportRequestException(HttpStatus.BAD_REQUEST, "Confirm the incident location");
        }
        if (!Boolean.TRUE.equals(request.sharingConsent())
                || !DEMO_CONSENT_POLICY_VERSION.equals(request.sharingConsentPolicyVersion())) {
            throw new ReportRequestException(HttpStatus.BAD_REQUEST,
                "Accept the current report-sharing policy");
        }
    }

    private boolean validText(String value, int maxLength) {
        return value != null && !value.isBlank() && value.length() <= maxLength;
    }

    private boolean validCoordinate(BigDecimal value, int limit) {
        return value != null && value.scale() <= 8 && value.abs().compareTo(BigDecimal.valueOf(limit)) <= 0;
    }

    public static class ReportRequestException extends RuntimeException {
        private final HttpStatus status;

        public ReportRequestException(HttpStatus status, String message) {
            super(message);
            this.status = status;
        }

        public HttpStatus getStatus() {
            return status;
        }
    }
}

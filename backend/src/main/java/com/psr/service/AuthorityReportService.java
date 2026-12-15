package com.psr.service;

import com.psr.dto.ReportPageResponse;
import com.psr.dto.ReportResponse;
import com.psr.dto.UpdateReportStatusRequest;
import com.psr.entity.AuthorityStaff;
import com.psr.entity.Report;
import com.psr.entity.ReportStatusHistory;
import com.psr.repository.AuthorityStaffRepository;
import com.psr.repository.ReportRepository;
import com.psr.repository.ReportStatusHistoryRepository;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthorityReportService {
    private final AuthorityStaffRepository staffRepository;
    private final ReportRepository reportRepository;
    private final ReportStatusHistoryRepository historyRepository;

    public AuthorityReportService(AuthorityStaffRepository staffRepository,
            ReportRepository reportRepository, ReportStatusHistoryRepository historyRepository) {
        this.staffRepository = staffRepository;
        this.reportRepository = reportRepository;
        this.historyRepository = historyRepository;
    }

    @Transactional(readOnly = true)
    public ReportPageResponse findAuthorityReports(Long staffId, int page, int size,
            String requestedStatus, String requestedCategory) {
        AuthorityStaff staff = requireStaff(staffId);
        if (page < 0 || size < 1 || size > 100 || (long) page * size > Integer.MAX_VALUE) {
            throw new ReportRequestException(HttpStatus.BAD_REQUEST,
                "Page must be non-negative and size must be between 1 and 100");
        }
        String status = normalizeStatusFilter(requestedStatus);
        String category = normalizeCategoryFilter(requestedCategory);
        Page<Report> reports = reportRepository.findAuthorityQueue(staff.getAuthorityId(), status, category,
            PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id")));
        return new ReportPageResponse(reports.map(ReportResponse::from).getContent(),
            reports.getNumber(), reports.getSize(), reports.getTotalElements(), reports.getTotalPages());
    }

    public record Summary(long submitted, long acknowledged, long inProgress, long resolved, long rejected) { }

    @Transactional(readOnly = true)
    public Summary summary(Long staffId) {
        var staff = requireStaff(staffId);
        var counts = new java.util.HashMap<String, Long>();
        for (Object[] row : reportRepository.countByAuthorityStatus(staff.getAuthorityId())) {
            if (row[0] != null) counts.put(row[0].toString(), ((Number) row[1]).longValue());
        }
        return new Summary(counts.getOrDefault("submitted", 0L), counts.getOrDefault("acknowledged", 0L),
            counts.getOrDefault("in_progress", 0L), counts.getOrDefault("resolved", 0L), counts.getOrDefault("rejected", 0L));
    }

    @Transactional
    public ReportResponse updateStatus(Long staffId, String publicReference, UpdateReportStatusRequest request) {
        AuthorityStaff staff = requireStaff(staffId);
        if (publicReference == null || !publicReference.matches("[0-9a-f]{32}")
                || request == null || request.status() == null) {
            throw new ReportRequestException(HttpStatus.BAD_REQUEST, "A report and target status are required");
        }
        String nextStatus = parseStatus(request.status());
        String note = request.note() == null ? null : request.note().trim();
        if (note != null && note.getBytes(StandardCharsets.UTF_8).length > 65535) {
            throw new ReportRequestException(HttpStatus.BAD_REQUEST, "Status note is too long");
        }
        if ("rejected".equals(nextStatus) && (note == null || note.isBlank())) {
            throw new ReportRequestException(HttpStatus.BAD_REQUEST, "A rejection reason is required");
        }

        Report report = reportRepository.findByPublicReferenceAndAuthorityIdForUpdate(
                publicReference, staff.getAuthorityId())
            .orElseThrow(() -> new ReportRequestException(HttpStatus.NOT_FOUND, "Report not found"));
        String currentStatus = report.getStatus();
        if (!isAllowedTransition(currentStatus, nextStatus)) {
            throw new ReportRequestException(HttpStatus.CONFLICT, "That status transition is not allowed");
        }

        LocalDateTime changedAt = LocalDateTime.now(ZoneOffset.UTC);
        report.transitionTo(nextStatus, changedAt);
        reportRepository.save(report);
        historyRepository.save(new ReportStatusHistory(report.getId(), currentStatus, nextStatus,
            staff.getId(), note, changedAt));
        return ReportResponse.from(report);
    }

    private AuthorityStaff requireStaff(Long staffId) {
        return staffRepository.findById(staffId).filter(AuthorityStaff::isActive)
            .orElseThrow(() -> new ReportRequestException(HttpStatus.UNAUTHORIZED, "Staff account is unavailable"));
    }

    private String normalizeStatusFilter(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        return parseStatus(status.trim());
    }

    private String normalizeCategoryFilter(String category) {
        if (category == null || category.isBlank()) {
            return null;
        }
        String normalized = category.trim().toLowerCase(Locale.ROOT);
        if (normalized.length() > 100) {
            throw new ReportRequestException(HttpStatus.BAD_REQUEST, "Service category is too long");
        }
        return normalized;
    }

    private String parseStatus(String status) {
        return switch (status.trim()) {
            case "SUBMITTED" -> "submitted";
            case "ACKNOWLEDGED" -> "acknowledged";
            case "IN_PROGRESS" -> "in_progress";
            case "RESOLVED" -> "resolved";
            case "REJECTED" -> "rejected";
            default -> throw new ReportRequestException(HttpStatus.BAD_REQUEST, "Invalid report status");
        };
    }

    private boolean isAllowedTransition(String currentStatus, String nextStatus) {
        if (currentStatus == null) {
            return false;
        }
        return switch (currentStatus) {
            case "submitted" -> "acknowledged".equals(nextStatus) || "rejected".equals(nextStatus);
            case "acknowledged" -> "in_progress".equals(nextStatus) || "rejected".equals(nextStatus);
            case "in_progress" -> "resolved".equals(nextStatus);
            case "resolved", "rejected" -> false;
            default -> false;
        };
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

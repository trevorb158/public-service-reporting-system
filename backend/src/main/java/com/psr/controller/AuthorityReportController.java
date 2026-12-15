package com.psr.controller;

import com.psr.dto.ErrorResponse;
import com.psr.dto.ReportHistoryEntryResponse;
import com.psr.dto.ReportPageResponse;
import com.psr.dto.ReportResponse;
import com.psr.dto.UpdateReportStatusRequest;
import com.psr.service.AuthorityReportService;
import com.psr.service.AuthorityReportService.ReportRequestException;
import com.psr.service.ReportHistoryService;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestController
@RequestMapping("/api/authority/reports")
@PreAuthorize("hasRole('AUTHORITY_STAFF')")
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class AuthorityReportController {
    private final AuthorityReportService reportService;
    private final ReportHistoryService historyService;

    public AuthorityReportController(AuthorityReportService reportService, ReportHistoryService historyService) {
        this.reportService = reportService;
        this.historyService = historyService;
    }

    @GetMapping("/summary")
    public AuthorityReportService.Summary summary(Authentication authentication) {
        return reportService.summary(staffId(authentication));
    }

    @GetMapping
    public ReportPageResponse list(Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String serviceCategory) {
        return reportService.findAuthorityReports(staffId(authentication), page, size, status, serviceCategory);
    }

    @GetMapping("/{publicReference}/history")
    public List<ReportHistoryEntryResponse> history(Authentication authentication,
            @PathVariable("publicReference") String publicReference) {
        return historyService.findForAuthorityStaff(staffId(authentication), publicReference);
    }

    @PatchMapping("/{publicReference}/status")
    public ReportResponse updateStatus(Authentication authentication,
            @PathVariable("publicReference") String publicReference,
            @RequestBody UpdateReportStatusRequest request) {
        return reportService.updateStatus(staffId(authentication), publicReference, request);
    }

    @ExceptionHandler(ReportRequestException.class)
    public ResponseEntity<ErrorResponse> handleReportError(ReportRequestException exception) {
        return ResponseEntity.status(exception.getStatus())
            .body(new ErrorResponse(exception.getMessage(), exception.getStatus().value()));
    }

    @ExceptionHandler(ReportHistoryService.ReportRequestException.class)
    public ResponseEntity<ErrorResponse> handleHistoryError(ReportHistoryService.ReportRequestException exception) {
        return ResponseEntity.status(exception.getStatus())
            .body(new ErrorResponse(exception.getMessage(), exception.getStatus().value()));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ErrorResponse> handleInvalidInput(Exception exception) {
        return ResponseEntity.badRequest().body(new ErrorResponse("Invalid report request", 400));
    }

    private Long staffId(Authentication authentication) {
        String principal = authentication.getName();
        if (!principal.matches("STAFF_[1-9][0-9]*_AUTH_[1-9][0-9]*")) {
            throw new AccessDeniedException("Invalid staff identity");
        }
        try {
            return Long.parseLong(principal.substring("STAFF_".length(), principal.indexOf("_AUTH_")));
        } catch (NumberFormatException exception) {
            throw new AccessDeniedException("Invalid staff identity", exception);
        }
    }
}

package com.psr.controller;

import com.psr.dto.CreateReportRequest;
import com.psr.dto.ErrorResponse;
import com.psr.dto.ReportPageResponse;
import com.psr.dto.ReportHistoryEntryResponse;
import com.psr.dto.ReportResponse;
import com.psr.service.PhotoStorageService;
import com.psr.service.ReportHistoryService;
import com.psr.service.ReportService;
import com.psr.service.ReportService.ReportRequestException;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestController
@RequestMapping("/api/resident/reports")
@PreAuthorize("hasRole('RESIDENT')")
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class ResidentReportController {
    private final PhotoStorageService photoStorage;
    private final ReportService reportService;
    private final ReportHistoryService historyService;

    public ResidentReportController(ReportService reportService, ReportHistoryService historyService, PhotoStorageService photoStorage) {
        this.photoStorage = photoStorage;
        this.reportService = reportService;
        this.historyService = historyService;
    }

    @PostMapping
    public ResponseEntity<ReportResponse> create(
            Authentication authentication, @RequestBody CreateReportRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String requestKey) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(reportService.create(residentId(authentication), request, requestKey));
    }

    @PostMapping("/photo-location")
    public PhotoStorageService.PhotoLocation photoLocation(@RequestParam("photo") MultipartFile photo) {
        return photoStorage.readLocation(photo);
    }

    @ExceptionHandler(PhotoStorageService.PhotoException.class)
    public ResponseEntity<ErrorResponse> handlePhotoError(PhotoStorageService.PhotoException exception) {
        return ResponseEntity.status(exception.getStatus())
            .body(new ErrorResponse(exception.getMessage(), exception.getStatus().value()));
    }

    @GetMapping("/mine")
    public ReportPageResponse mine(Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return reportService.findMine(residentId(authentication), page, size);
    }

    @GetMapping("/{publicReference}/history")
    public List<ReportHistoryEntryResponse> history(Authentication authentication,
            @PathVariable("publicReference") String publicReference) {
        return historyService.findForResident(residentId(authentication), publicReference);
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

    private Long residentId(Authentication authentication) {
        String principal = authentication.getName();
        if (!principal.matches("RESIDENT_[1-9][0-9]*")) {
            throw new AccessDeniedException("Invalid resident identity");
        }
        try {
            return Long.parseLong(principal.substring("RESIDENT_".length()));
        } catch (NumberFormatException exception) {
            throw new AccessDeniedException("Invalid resident identity", exception);
        }
    }
}

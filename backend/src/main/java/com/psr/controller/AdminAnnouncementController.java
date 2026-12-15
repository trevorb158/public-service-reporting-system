package com.psr.controller;

import com.psr.dto.ErrorResponse;
import com.psr.service.AnnouncementService;
import com.psr.service.AdminAuditService;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import com.psr.service.PhotoStorageService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/admin/announcements")
@PreAuthorize("hasRole('SUPERADMIN')")
public class AdminAnnouncementController {
    private final AnnouncementService announcements;
    private final AdminAuditService audit;
    public AdminAnnouncementController(AnnouncementService announcements, AdminAuditService audit) {
        this.announcements = announcements; this.audit = audit;
    }

    @GetMapping
    public AnnouncementService.Page list(@RequestParam(defaultValue = "0") int page) {
        return announcements.list(page, true);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Transactional
    public ResponseEntity<?> create(@RequestParam long authorityId, @RequestParam String title,
            @RequestParam String body, @RequestParam String credit, @RequestParam String license,
            @RequestParam(required = false) String sourceUrl, @RequestParam("photos") MultipartFile[] photos, Authentication actor) {
        long id = announcements.create(authorityId, title, body, credit, sourceUrl, license, photos);
        audit.record(actor, "ANNOUNCEMENT_CREATED", id);
        return ResponseEntity.status(HttpStatus.CREATED).body(java.util.Map.of("id", id));
    }

    @PostMapping(path = "/{id}/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Transactional
    public ResponseEntity<Void> addPhotos(@PathVariable long id, @RequestParam String credit,
            @RequestParam(required = false) String sourceUrl, @RequestParam String license,
            @RequestParam("photos") MultipartFile[] photos, Authentication actor) {
        announcements.addPhotos(id, credit, sourceUrl, license, photos);
        audit.record(actor, "ANNOUNCEMENT_PHOTOS_ADDED", id);
        return ResponseEntity.noContent().build();
    }

    public record Details(String title, String body) { }

    @PatchMapping("/{id}/details")
    @Transactional
    public ResponseEntity<Void> updateDetails(@PathVariable long id, @RequestBody Details details, Authentication actor) {
        if (details == null) throw new IllegalArgumentException("Announcement details are required.");
        announcements.updateDetails(id, details.title(), details.body());
        audit.record(actor, "ANNOUNCEMENT_UPDATED", id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> publish(@PathVariable long id, @RequestParam boolean published, Authentication actor) {
        announcements.setPublished(id, published);
        audit.record(actor, published ? "ANNOUNCEMENT_PUBLISHED" : "ANNOUNCEMENT_HIDDEN", id);
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(PhotoStorageService.PhotoException.class)
    public ResponseEntity<ErrorResponse> photoError(PhotoStorageService.PhotoException exception) {
        return ResponseEntity.status(exception.getStatus())
            .body(new ErrorResponse(exception.getMessage(), exception.getStatus().value()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> invalid(IllegalArgumentException exception) {
        return ResponseEntity.badRequest().body(new ErrorResponse(exception.getMessage(), 400));
    }
}

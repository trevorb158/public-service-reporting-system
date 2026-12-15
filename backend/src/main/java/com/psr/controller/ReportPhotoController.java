package com.psr.controller;

import com.psr.dto.ErrorResponse;
import com.psr.service.PhotoStorageService;
import com.psr.service.ReportPhotoService;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class ReportPhotoController {
    private final ReportPhotoService photos;
    public ReportPhotoController(ReportPhotoService photos) { this.photos = photos; }

    @PostMapping(value = "/resident/reports/{publicReference}/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('RESIDENT')")
    public ResponseEntity<Void> upload(Authentication authentication, @PathVariable String publicReference,
            @RequestPart("photo") MultipartFile photo) {
        photos.uploadForResident(residentId(authentication), publicReference, photo);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/resident/reports/{publicReference}/photo")
    @PreAuthorize("hasRole('RESIDENT')")
    public ResponseEntity<byte[]> residentPhoto(Authentication authentication, @PathVariable String publicReference) {
        return image(photos.forResident(residentId(authentication), publicReference));
    }

    @GetMapping("/authority/reports/{publicReference}/photo")
    @PreAuthorize("hasRole('AUTHORITY_STAFF')")
    public ResponseEntity<byte[]> authorityPhoto(Authentication authentication, @PathVariable String publicReference) {
        return image(photos.forAuthorityStaff(staffId(authentication), publicReference));
    }

    @ExceptionHandler(PhotoStorageService.PhotoException.class)
    public ResponseEntity<ErrorResponse> photoError(PhotoStorageService.PhotoException exception) {
        return ResponseEntity.status(exception.getStatus())
            .body(new ErrorResponse(exception.getMessage(), exception.getStatus().value()));
    }

    @ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponse> tooLarge(Exception exception) {
        return ResponseEntity.status(413).body(new ErrorResponse("The image must be no larger than 10 MiB.", 413));
    }

    private ResponseEntity<byte[]> image(PhotoStorageService.PhotoContent photo) {
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(photo.contentType()))
            .cacheControl(CacheControl.noStore()).header("X-Content-Type-Options", "nosniff")
            .header(HttpHeaders.CONTENT_LENGTH, Integer.toString(photo.bytes().length)).body(photo.bytes());
    }

    private Long residentId(Authentication authentication) {
        String name = authentication.getName();
        if (!name.matches("RESIDENT_[1-9][0-9]*")) throw new AccessDeniedException("Invalid resident identity");
        try { return Long.parseLong(name.substring(9)); }
        catch (NumberFormatException exception) { throw new AccessDeniedException("Invalid resident identity", exception); }
    }

    private Long staffId(Authentication authentication) {
        String name = authentication.getName();
        if (!name.matches("STAFF_[1-9][0-9]*_AUTH_[1-9][0-9]*")) throw new AccessDeniedException("Invalid staff identity");
        try { return Long.parseLong(name.substring(6, name.indexOf("_AUTH_"))); }
        catch (NumberFormatException exception) { throw new AccessDeniedException("Invalid staff identity", exception); }
    }
}

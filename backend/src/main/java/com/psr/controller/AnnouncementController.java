package com.psr.controller;

import com.psr.dto.ErrorResponse;
import com.psr.service.AnnouncementService;
import com.psr.service.PhotoStorageService;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/announcements")
public class AnnouncementController {
    private final AnnouncementService announcements;
    public AnnouncementController(AnnouncementService announcements) { this.announcements = announcements; }

    @GetMapping
    public ResponseEntity<AnnouncementService.Page> list(@RequestParam(defaultValue = "0") int page) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(announcements.list(page, false));
    }

    @GetMapping("/photos/{id}")
    public ResponseEntity<byte[]> photo(@PathVariable long id) {
        var photo = announcements.readPhoto(id);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
            .contentType(MediaType.parseMediaType(photo.contentType())).body(photo.bytes());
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

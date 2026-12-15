package com.psr.controller;

import com.psr.service.ReportContactService;
import com.psr.service.ReportService.ReportRequestException;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/authority/reports")
@PreAuthorize("hasRole('AUTHORITY_STAFF')")
public class ReportContactController {
    private final ReportContactService contacts;
    public ReportContactController(ReportContactService contacts) { this.contacts = contacts; }

    public record Contact(String phoneNumber) { }

    @GetMapping("/{reference}/contact")
    public ResponseEntity<Contact> contact(Authentication authentication, @PathVariable String reference) {
        String name = authentication.getName();
        if (!name.matches("STAFF_[1-9][0-9]*_AUTH_[1-9][0-9]*")) throw new AccessDeniedException("Invalid staff identity");
        Long id;
        try { id = Long.parseLong(name.substring(6, name.indexOf("_AUTH_"))); }
        catch (NumberFormatException exception) { throw new AccessDeniedException("Invalid staff identity", exception); }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new Contact(contacts.phoneForOfficer(id, reference)));
    }
}

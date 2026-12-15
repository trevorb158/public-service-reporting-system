package com.psr.service;

import com.psr.entity.AuthorityStaff;
import com.psr.entity.Report;
import com.psr.repository.AuthorityStaffRepository;
import com.psr.repository.ReportRepository;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ReportPhotoService {
    private static final Pattern REFERENCE = Pattern.compile("[0-9a-f]{32}");
    private final ReportRepository reports;
    private final AuthorityStaffRepository staff;
    private final PhotoStorageService storage;

    public ReportPhotoService(ReportRepository reports, AuthorityStaffRepository staff, PhotoStorageService storage) {
        this.reports = reports;
        this.staff = staff;
        this.storage = storage;
    }

    @Transactional
    public void uploadForResident(Long residentId, String reference, MultipartFile file) {
        requireReference(reference);
        Report report = reports.findByPublicReferenceAndResidentIdForUpdate(reference, residentId)
            .orElseThrow(() -> new PhotoStorageService.PhotoException(HttpStatus.NOT_FOUND, "Report not found."));
        if (report.hasPhoto()) throw new PhotoStorageService.PhotoException(HttpStatus.CONFLICT, "This report already has a photo.");
        PhotoStorageService.StoredPhoto saved = storage.save(file);
        try {
            report.attachPhoto(saved.storageKey());
            reports.saveAndFlush(report);
        } catch (RuntimeException exception) {
            storage.delete(saved.storageKey());
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public PhotoStorageService.PhotoContent forResident(Long residentId, String reference) {
        Report report = ownedReport(reference, reports.findByPublicReferenceAndResidentId(reference, residentId).orElse(null));
        return storedPhoto(report);
    }

    @Transactional(readOnly = true)
    public PhotoStorageService.PhotoContent forAuthorityStaff(Long staffId, String reference) {
        AuthorityStaff currentStaff = staff.findById(staffId).filter(AuthorityStaff::isActive)
            .orElseThrow(() -> new PhotoStorageService.PhotoException(HttpStatus.NOT_FOUND, "Photo not found."));
        Report report = reports.findByPublicReferenceAndAuthorityId(reference, currentStaff.getAuthorityId())
            .orElseThrow(() -> new PhotoStorageService.PhotoException(HttpStatus.NOT_FOUND, "Photo not found."));
        return storedPhoto(report);
    }

    private Report ownedReport(String reference, Report report) {
        requireReference(reference);
        if (report == null) throw new PhotoStorageService.PhotoException(HttpStatus.NOT_FOUND, "Photo not found.");
        return report;
    }

    private PhotoStorageService.PhotoContent storedPhoto(Report report) {
        if (!report.hasPhoto() || report.getPhotoStorageKey() == null) {
            throw new PhotoStorageService.PhotoException(HttpStatus.NOT_FOUND, "Photo not found.");
        }
        return storage.read(report.getPhotoStorageKey());
    }

    private void requireReference(String reference) {
        if (reference == null || !REFERENCE.matcher(reference).matches()) {
            throw new PhotoStorageService.PhotoException(HttpStatus.NOT_FOUND, "Report not found.");
        }
    }
}

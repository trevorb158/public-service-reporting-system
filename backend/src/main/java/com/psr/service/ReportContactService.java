package com.psr.service;

import com.psr.entity.AuthorityStaff;
import com.psr.repository.AuthorityStaffRepository;
import com.psr.repository.ReportRepository;
import com.psr.repository.ResidentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReportContactService {
    private final AuthorityStaffRepository staff;
    private final ReportRepository reports;
    private final ResidentRepository residents;

    public ReportContactService(AuthorityStaffRepository staff, ReportRepository reports, ResidentRepository residents) {
        this.staff = staff;
        this.reports = reports;
        this.residents = residents;
    }

    @Transactional(readOnly = true)
    public String phoneForOfficer(Long staffId, String reference) {
        if (reference == null || !reference.matches("[0-9a-f]{32}")) throw unavailable();
        var officer = staff.findById(staffId).filter(AuthorityStaff::isActive).orElseThrow(this::unavailable);
        var report = reports.findByPublicReferenceAndAuthorityId(reference, officer.getAuthorityId())
            .filter(r -> r.hasContactConsent()).orElseThrow(this::unavailable);
        return residents.findById(report.getResidentId()).orElseThrow(this::unavailable).getPhoneNumber();
    }

    private ReportService.ReportRequestException unavailable() {
        return new ReportService.ReportRequestException(HttpStatus.NOT_FOUND, "Contact information is unavailable.");
    }
}

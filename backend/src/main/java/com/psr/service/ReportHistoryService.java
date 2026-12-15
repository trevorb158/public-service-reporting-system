package com.psr.service;

import com.psr.dto.ReportHistoryEntryResponse;
import com.psr.entity.AuthorityStaff;
import com.psr.entity.Report;
import com.psr.repository.AuthorityStaffRepository;
import com.psr.repository.ReportRepository;
import com.psr.repository.ReportStatusHistoryRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReportHistoryService {
    private final AuthorityStaffRepository staffRepository;
    private final ReportRepository reportRepository;
    private final ReportStatusHistoryRepository historyRepository;

    public ReportHistoryService(AuthorityStaffRepository staffRepository,
            ReportRepository reportRepository, ReportStatusHistoryRepository historyRepository) {
        this.staffRepository = staffRepository;
        this.reportRepository = reportRepository;
        this.historyRepository = historyRepository;
    }

    @Transactional(readOnly = true)
    public List<ReportHistoryEntryResponse> findForResident(Long residentId, String publicReference) {
        Report report = findResidentReport(residentId, publicReference);
        return historyRepository.findByReportIdOrderByChangedAtAscIdAsc(report.getId()).stream()
            .map(ReportHistoryEntryResponse::from)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<ReportHistoryEntryResponse> findForAuthorityStaff(Long staffId, String publicReference) {
        AuthorityStaff staff = staffRepository.findById(staffId).filter(AuthorityStaff::isActive)
            .orElseThrow(() -> new ReportRequestException("Report not found"));
        Report report = reportRepository.findByPublicReferenceAndAuthorityId(publicReference, staff.getAuthorityId())
            .orElseThrow(() -> new ReportRequestException("Report not found"));
        return historyRepository.findByReportIdOrderByChangedAtAscIdAsc(report.getId()).stream()
            .map(ReportHistoryEntryResponse::from)
            .toList();
    }

    private Report findResidentReport(Long residentId, String publicReference) {
        return reportRepository.findByPublicReferenceAndResidentId(publicReference, residentId)
            .orElseThrow(() -> new ReportRequestException("Report not found"));
    }

    public static class ReportRequestException extends RuntimeException {
        private final HttpStatus status = HttpStatus.NOT_FOUND;

        public ReportRequestException(String message) {
            super(message);
        }

        public HttpStatus getStatus() {
            return status;
        }
    }
}

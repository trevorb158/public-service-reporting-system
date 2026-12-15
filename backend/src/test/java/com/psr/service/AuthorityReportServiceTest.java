package com.psr.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.psr.dto.ReportPageResponse;
import com.psr.dto.ReportResponse;
import com.psr.dto.UpdateReportStatusRequest;
import com.psr.entity.AuthorityStaff;
import com.psr.entity.Report;
import com.psr.entity.ReportStatusHistory;
import com.psr.repository.AuthorityStaffRepository;
import com.psr.repository.ReportRepository;
import com.psr.repository.ReportStatusHistoryRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AuthorityReportServiceTest {
    private static final String REFERENCE = "0123456789abcdef0123456789abcdef";
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 7, 10, 0);

    @Mock
    private AuthorityStaffRepository staffRepository;
    @Mock
    private ReportRepository reportRepository;
    @Mock
    private ReportStatusHistoryRepository historyRepository;

    private AuthorityReportService service;
    private AuthorityStaff staff;

    @BeforeEach
    void setUp() {
        service = new AuthorityReportService(staffRepository, reportRepository, historyRepository);
        staff = mock(AuthorityStaff.class);
        when(staff.isActive()).thenReturn(true);
        when(staffRepository.findById(8L)).thenReturn(Optional.of(staff));
    }

    @Test
    void queueIsScopedToStaffAccountsCurrentAuthority() {
        when(staff.getAuthorityId()).thenReturn(4L);
        Report report = report(20L);
        when(reportRepository.findAuthorityQueue(any(), any(), any(), any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of(report)));

        ReportPageResponse response = service.findAuthorityReports(8L, 0, 10, null, null);

        assertEquals(1, response.content().size());
        assertEquals("SUBMITTED", response.content().get(0).status());
        ArgumentCaptor<Long> authorityId = ArgumentCaptor.forClass(Long.class);
        verify(reportRepository).findAuthorityQueue(authorityId.capture(), any(), any(), any(Pageable.class));
        assertEquals(4L, authorityId.getValue());
    }

    @Test
    void validStatusChangeSavesReportAndStaffHistory() {
        when(staff.getAuthorityId()).thenReturn(4L);
        Report report = report(20L);
        when(reportRepository.findByPublicReferenceAndAuthorityIdForUpdate(REFERENCE, 4L))
            .thenReturn(Optional.of(report));

        ReportResponse response = service.updateStatus(8L, REFERENCE,
            new UpdateReportStatusRequest("ACKNOWLEDGED", "Received for review"));

        assertEquals("ACKNOWLEDGED", response.status());
        assertEquals("acknowledged", report.getStatus());
        verify(reportRepository).save(report);
        ArgumentCaptor<ReportStatusHistory> history = ArgumentCaptor.forClass(ReportStatusHistory.class);
        verify(historyRepository).save(history.capture());
        assertEquals("submitted", history.getValue().getPreviousStatus());
        assertEquals("acknowledged", history.getValue().getNewStatus());
        assertEquals("AUTHORITY_STAFF", history.getValue().getActorType());
        assertEquals("Received for review", history.getValue().getNote());
    }

    @Test
    void rejectionRequiresAReasonBeforeLookingUpReport() {
        AuthorityReportService.ReportRequestException error = assertThrows(
            AuthorityReportService.ReportRequestException.class,
            () -> service.updateStatus(8L, REFERENCE, new UpdateReportStatusRequest("REJECTED", "  ")));

        assertEquals(400, error.getStatus().value());
        verify(reportRepository, never()).findByPublicReferenceAndAuthorityIdForUpdate(REFERENCE, 4L);
    }

    @Test
    void invalidTransitionDoesNotWriteReportOrHistory() {
        when(staff.getAuthorityId()).thenReturn(4L);
        Report report = report(20L);
        when(reportRepository.findByPublicReferenceAndAuthorityIdForUpdate(REFERENCE, 4L))
            .thenReturn(Optional.of(report));

        AuthorityReportService.ReportRequestException error = assertThrows(
            AuthorityReportService.ReportRequestException.class,
            () -> service.updateStatus(8L, REFERENCE, new UpdateReportStatusRequest("IN_PROGRESS", "Working")));

        assertEquals(409, error.getStatus().value());
        verify(reportRepository, never()).save(any(Report.class));
        verify(historyRepository, never()).save(any(ReportStatusHistory.class));
    }

    @Test
    void missingOrOtherAuthorityReportUsesNotFound() {
        when(staff.getAuthorityId()).thenReturn(4L);
        when(reportRepository.findByPublicReferenceAndAuthorityIdForUpdate(REFERENCE, 4L))
            .thenReturn(Optional.empty());

        AuthorityReportService.ReportRequestException error = assertThrows(
            AuthorityReportService.ReportRequestException.class,
            () -> service.updateStatus(8L, REFERENCE, new UpdateReportStatusRequest("ACKNOWLEDGED", null)));

        assertEquals(404, error.getStatus().value());
        verify(historyRepository, never()).save(any(ReportStatusHistory.class));
    }

    private Report report(Long id) {
        Report report = new Report(3L, 4L, "roads", "Road issue", "Pothole by the junction", "Near school",
            new BigDecimal("-3.10000000"), new BigDecimal("36.60000000"), "manual_entry", null, null,
            REFERENCE, "demo-v1", "demo-pilot", NOW);
        ReflectionTestUtils.setField(report, "id", id);
        return report;
    }
}

package com.psr.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.psr.dto.ReportHistoryEntryResponse;
import com.psr.entity.AuthorityStaff;
import com.psr.entity.Report;
import com.psr.entity.ReportStatusHistory;
import com.psr.repository.AuthorityStaffRepository;
import com.psr.repository.ReportRepository;
import com.psr.repository.ReportStatusHistoryRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ReportHistoryServiceTest {
    private static final String REFERENCE = "0123456789abcdef0123456789abcdef";

    @Mock
    private AuthorityStaffRepository staffRepository;
    @Mock
    private ReportRepository reportRepository;
    @Mock
    private ReportStatusHistoryRepository historyRepository;

    private ReportHistoryService service;

    @BeforeEach
    void setUp() {
        service = new ReportHistoryService(staffRepository, reportRepository, historyRepository);
    }

    @Test
    void residentGetsOnlyHistoryForOwnedReportAndSafeActorType() {
        Report report = report(17L);
        when(reportRepository.findByPublicReferenceAndResidentId(REFERENCE, 4L))
            .thenReturn(Optional.of(report));
        ReportStatusHistory entry = new ReportStatusHistory(17L, 4L,
            LocalDateTime.of(2026, 12, 7, 10, 0));
        when(historyRepository.findByReportIdOrderByChangedAtAscIdAsc(17L)).thenReturn(List.of(entry));

        List<ReportHistoryEntryResponse> result = service.findForResident(4L, REFERENCE);

        assertEquals(1, result.size());
        assertEquals("SUBMITTED", result.get(0).status());
        assertEquals("RESIDENT", result.get(0).actorType());
        assertEquals(null, result.get(0).previousStatus());
        verify(reportRepository).findByPublicReferenceAndResidentId(REFERENCE, 4L);
    }

    @Test
    void residentCannotReadHistoryForAnotherResidentsReport() {
        when(reportRepository.findByPublicReferenceAndResidentId(REFERENCE, 5L))
            .thenReturn(Optional.empty());

        assertThrows(ReportHistoryService.ReportRequestException.class,
            () -> service.findForResident(5L, REFERENCE));

        verify(historyRepository, never()).findByReportIdOrderByChangedAtAscIdAsc(org.mockito.ArgumentMatchers.anyLong());
    }

    @Test
    void staffHistoryLookupUsesStaffAccountsCurrentAuthority() {
        AuthorityStaff staff = mock(AuthorityStaff.class);
        Report report = report(29L);
        when(staffRepository.findById(8L)).thenReturn(Optional.of(staff));
        when(staff.isActive()).thenReturn(true);
        when(staff.getAuthorityId()).thenReturn(12L);
        when(reportRepository.findByPublicReferenceAndAuthorityId(REFERENCE, 12L))
            .thenReturn(Optional.of(report));
        ReportStatusHistory entry = new ReportStatusHistory(29L, "submitted", "acknowledged",
            8L, "Received", LocalDateTime.of(2026, 12, 7, 10, 5));
        when(historyRepository.findByReportIdOrderByChangedAtAscIdAsc(29L)).thenReturn(List.of(entry));

        List<ReportHistoryEntryResponse> result = service.findForAuthorityStaff(8L, REFERENCE);

        assertEquals("ACKNOWLEDGED", result.get(0).status());
        assertEquals("SUBMITTED", result.get(0).previousStatus());
        assertEquals("AUTHORITY_STAFF", result.get(0).actorType());
        assertEquals("Received", result.get(0).note());
        verify(reportRepository).findByPublicReferenceAndAuthorityId(REFERENCE, 12L);
    }

    @Test
    void staffCannotReadHistoryOutsideCurrentAuthority() {
        AuthorityStaff staff = mock(AuthorityStaff.class);
        when(staffRepository.findById(8L)).thenReturn(Optional.of(staff));
        when(staff.isActive()).thenReturn(true);
        when(staff.getAuthorityId()).thenReturn(12L);
        when(reportRepository.findByPublicReferenceAndAuthorityId(REFERENCE, 12L))
            .thenReturn(Optional.empty());

        assertThrows(ReportHistoryService.ReportRequestException.class,
            () -> service.findForAuthorityStaff(8L, REFERENCE));

        verify(historyRepository, never()).findByReportIdOrderByChangedAtAscIdAsc(org.mockito.ArgumentMatchers.anyLong());
    }

    private Report report(Long id) {
        Report report = mock(Report.class);
        when(report.getId()).thenReturn(id);
        return report;
    }
}

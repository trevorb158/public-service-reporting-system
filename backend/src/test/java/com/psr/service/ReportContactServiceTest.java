package com.psr.service;

import com.psr.entity.AuthorityStaff;
import com.psr.entity.Report;
import com.psr.entity.Resident;
import com.psr.repository.AuthorityStaffRepository;
import com.psr.repository.ReportRepository;
import com.psr.repository.ResidentRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class ReportContactServiceTest {
    private static final String REF = "0123456789abcdef0123456789abcdef";
    private final AuthorityStaffRepository staff = mock(AuthorityStaffRepository.class);
    private final ReportRepository reports = mock(ReportRepository.class);
    private final ResidentRepository residents = mock(ResidentRepository.class);
    private final ReportContactService service = new ReportContactService(staff, reports, residents);

    @Test
    void assignedActiveOfficerCanSeeConsentedContact() {
        var officer = new AuthorityStaff("officer", "hash", "Officer", 7L);
        var report = mock(Report.class);
        var resident = new Resident("+255712345678", "hash", "Resident");
        when(staff.findById(3L)).thenReturn(Optional.of(officer));
        when(reports.findByPublicReferenceAndAuthorityId(REF, 7L)).thenReturn(Optional.of(report));
        when(report.hasContactConsent()).thenReturn(true);
        when(report.getResidentId()).thenReturn(4L);
        when(residents.findById(4L)).thenReturn(Optional.of(resident));
        assertThat(service.phoneForOfficer(3L, REF)).isEqualTo("+255712345678");
    }

    @Test
    void noConsentDoesNotLookUpResident() {
        var officer = new AuthorityStaff("officer", "hash", "Officer", 7L);
        var report = mock(Report.class);
        when(staff.findById(3L)).thenReturn(Optional.of(officer));
        when(reports.findByPublicReferenceAndAuthorityId(REF, 7L)).thenReturn(Optional.of(report));
        assertThatThrownBy(() -> service.phoneForOfficer(3L, REF))
            .isInstanceOf(ReportService.ReportRequestException.class);
        verifyNoInteractions(residents);
    }

    @Test
    void otherDeskCannotSeeContact() {
        var officer = new AuthorityStaff("officer", "hash", "Officer", 8L);
        when(staff.findById(3L)).thenReturn(Optional.of(officer));
        when(reports.findByPublicReferenceAndAuthorityId(REF, 8L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.phoneForOfficer(3L, REF))
            .isInstanceOf(ReportService.ReportRequestException.class);
        verifyNoInteractions(residents);
    }

    @Test
    void inactiveOfficerCannotSeeContact() {
        var officer = mock(AuthorityStaff.class);
        when(staff.findById(3L)).thenReturn(Optional.of(officer));
        assertThatThrownBy(() -> service.phoneForOfficer(3L, REF))
            .isInstanceOf(ReportService.ReportRequestException.class);
        verifyNoInteractions(reports, residents);
    }
}

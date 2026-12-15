package com.psr.service;

import com.psr.entity.AuthorityStaff;
import com.psr.repository.AuthorityStaffRepository;
import com.psr.repository.ReportRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class ReportPhotoServiceTest {
    private static final String REFERENCE = "0123456789abcdef0123456789abcdef";
    private final ReportRepository reports = mock(ReportRepository.class);
    private final AuthorityStaffRepository staff = mock(AuthorityStaffRepository.class);
    private final PhotoStorageService storage = mock(PhotoStorageService.class);
    private final ReportPhotoService service = new ReportPhotoService(reports, staff, storage);

    @Test
    void residentCannotReadAnotherResidentsPhoto() {
        when(reports.findByPublicReferenceAndResidentId(REFERENCE, 2L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.forResident(2L, REFERENCE))
            .isInstanceOfSatisfying(PhotoStorageService.PhotoException.class,
                e -> org.assertj.core.api.Assertions.assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
        verifyNoInteractions(storage);
    }

    @Test
    void officerCannotReadPhotoOutsideTheirAuthority() {
        var officer = new AuthorityStaff("officer", "hash", "Officer", 7L);
        when(staff.findById(3L)).thenReturn(Optional.of(officer));
        when(reports.findByPublicReferenceAndAuthorityId(REFERENCE, 7L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.forAuthorityStaff(3L, REFERENCE))
            .isInstanceOf(PhotoStorageService.PhotoException.class);
        verify(reports).findByPublicReferenceAndAuthorityId(REFERENCE, 7L);
        verifyNoInteractions(storage);
    }

    @Test
    void inactiveOfficerCannotReadPhoto() {
        var officer = mock(AuthorityStaff.class);
        when(officer.isActive()).thenReturn(false);
        when(staff.findById(3L)).thenReturn(Optional.of(officer));
        assertThatThrownBy(() -> service.forAuthorityStaff(3L, REFERENCE))
            .isInstanceOf(PhotoStorageService.PhotoException.class);
        verifyNoInteractions(reports, storage);
    }

    @Test
    void residentCannotUploadToAnotherResidentsReport() {
        when(reports.findByPublicReferenceAndResidentIdForUpdate(REFERENCE, 2L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.uploadForResident(2L, REFERENCE, null))
            .isInstanceOf(PhotoStorageService.PhotoException.class);
        verifyNoInteractions(storage);
    }
}

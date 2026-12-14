package com.psr.service;

import com.psr.entity.AuthorityStaff;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("test")
class StaffProvisioningTest {
    @Autowired
    private AuthorityStaffService service;

    @Test
    void createsOnceAndDoesNotChangeExistingAccount() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.queryForObject(anyString(), eq(Integer.class), eq(1L))).thenReturn(1);
        assertTrue(StaffProvisioning.provision(jdbc, service, "local_staff", "test-value", "Staff", 1L));
        AuthorityStaff first = service.findByUsername("local_staff").orElseThrow();
        assertFalse(StaffProvisioning.provision(jdbc, service, "local_staff", "another-value", "Changed", 1L));
        AuthorityStaff second = service.findByUsername("local_staff").orElseThrow();
        assertEquals(first.getId(), second.getId());
        assertTrue(first.getPasswordHash().equals(second.getPasswordHash()));
        assertEquals("Staff", second.getFullName());
    }

    @Test
    void rejectsMissingOrDifferentAuthority() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        AuthorityStaffService staff = mock(AuthorityStaffService.class);
        when(jdbc.queryForObject(anyString(), eq(Integer.class), eq(1L))).thenReturn(0);
        assertThrows(IllegalArgumentException.class, () ->
            StaffProvisioning.provision(jdbc, staff, "local_staff", "test-value", "Staff", 1L));
        verifyNoInteractions(staff);

        when(jdbc.queryForObject(anyString(), eq(Integer.class), eq(1L))).thenReturn(1);
        when(staff.findByUsername("local_staff"))
            .thenReturn(Optional.of(new AuthorityStaff("local_staff", "unused", "Staff", 2L)));
        assertThrows(IllegalStateException.class, () ->
            StaffProvisioning.provision(jdbc, staff, "local_staff", "test-value", "Staff", 1L));
        verify(staff, never()).createStaff(anyString(), anyString(), anyString(), anyLong());
    }
}

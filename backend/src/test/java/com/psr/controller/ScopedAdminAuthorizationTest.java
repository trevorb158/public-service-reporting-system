package com.psr.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ScopedAdminAuthorizationTest {
    @Autowired MockMvc mvc;

    @Test
    @WithMockUser(roles = "SUPERADMIN")
    void superadminCannotReadAuthorityReportQueue() throws Exception {
        mvc.perform(get("/api/authority/reports")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "SUPERADMIN")
    void superadminCannotReadResidentReports() throws Exception {
        mvc.perform(get("/api/resident/reports/mine")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "RESIDENT")
    void residentCannotUseSuperadminApi() throws Exception {
        mvc.perform(get("/api/admin/authorities")).andExpect(status().isForbidden());
    }
}

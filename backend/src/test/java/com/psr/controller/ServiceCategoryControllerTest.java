package com.psr.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Transactional
class ServiceCategoryControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS authority (service_category VARCHAR(100) NOT NULL)");
        jdbcTemplate.update("DELETE FROM authority");
    }

    @Test
    void signedInResidentReceivesDistinctCategoriesFromDatabase() throws Exception {
        jdbcTemplate.update("INSERT INTO authority (service_category) VALUES (?), (?), (?)",
            "water", "roads", "water");

        mockMvc.perform(get("/api/reference/service-categories").with(user("resident").roles("RESIDENT")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(2)))
            .andExpect(jsonPath("$[0].code").value("roads"))
            .andExpect(jsonPath("$[1].code").value("water"));
        mockMvc.perform(get("/api/reference/service-categories").with(user("staff").roles("AUTHORITY_STAFF")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void anonymousCannotAccessReferenceCategories() throws Exception {
        mockMvc.perform(get("/api/reference/service-categories"))
            .andExpect(status().isUnauthorized());
    }
}

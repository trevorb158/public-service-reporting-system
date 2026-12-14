package com.psr.service;

import com.psr.dto.ServiceCategoryResponse;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class ServiceCategoryService {
    private final JdbcTemplate jdbcTemplate;

    public ServiceCategoryService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<ServiceCategoryResponse> findCategories() {
        return jdbcTemplate.queryForList(
                "SELECT DISTINCT service_category FROM authority ORDER BY service_category",
                String.class)
            .stream()
            .map(ServiceCategoryResponse::new)
            .toList();
    }
}

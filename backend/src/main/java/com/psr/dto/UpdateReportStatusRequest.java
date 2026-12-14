package com.psr.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;

public record UpdateReportStatusRequest(String status, String note) {
    @JsonAnySetter
    public void rejectUnknownField(String name, Object value) {
        throw new IllegalArgumentException("Unexpected status update field");
    }
}

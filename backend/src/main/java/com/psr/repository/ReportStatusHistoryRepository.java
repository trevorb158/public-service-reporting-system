package com.psr.repository;

import com.psr.entity.ReportStatusHistory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportStatusHistoryRepository extends JpaRepository<ReportStatusHistory, Long> {
    List<ReportStatusHistory> findByReportIdOrderByChangedAtAscIdAsc(Long reportId);
}

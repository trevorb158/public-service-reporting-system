package com.psr.repository;

import com.psr.entity.AdminAudit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminAuditRepository extends JpaRepository<AdminAudit, Long> { }

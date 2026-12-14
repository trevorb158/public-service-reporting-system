package com.psr.repository;

import com.psr.entity.SystemAdmin;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SystemAdminRepository extends JpaRepository<SystemAdmin, Long> {
    Optional<SystemAdmin> findByUsername(String username);
}

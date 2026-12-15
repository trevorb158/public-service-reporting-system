package com.psr.repository;

import com.psr.entity.AccountRecovery;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AccountRecoveryRepository extends JpaRepository<AccountRecovery, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM AccountRecovery r WHERE r.principal = :principal")
    Optional<AccountRecovery> lockForUpdate(@Param("principal") String principal);
}

package com.psr.repository;

import com.psr.entity.Report;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ReportRepository extends JpaRepository<Report, Long> {
    Optional<Report> findByResidentIdAndRequestKey(Long residentId, String requestKey);

    Page<Report> findByResidentId(Long residentId, Pageable pageable);

    Optional<Report> findByPublicReferenceAndResidentId(String publicReference, Long residentId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Report r WHERE r.publicReference = :publicReference AND r.residentId = :residentId")
    Optional<Report> findByPublicReferenceAndResidentIdForUpdate(
            @Param("publicReference") String publicReference,
            @Param("residentId") Long residentId);

    Optional<Report> findByPublicReferenceAndAuthorityId(String publicReference, Long authorityId);

    @Query("SELECT LOWER(r.status), COUNT(r) FROM Report r WHERE r.authorityId = :authorityId GROUP BY LOWER(r.status)")
    java.util.List<Object[]> countByAuthorityStatus(@Param("authorityId") Long authorityId);

    @Query("SELECT r FROM Report r WHERE r.authorityId = :authorityId "
        + "AND (:status IS NULL OR LOWER(r.status) = :status) "
        + "AND (:serviceCategory IS NULL OR LOWER(r.serviceCategory) = :serviceCategory)")
    Page<Report> findAuthorityQueue(@Param("authorityId") Long authorityId,
            @Param("status") String status, @Param("serviceCategory") String serviceCategory,
            Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Report r WHERE r.publicReference = :publicReference AND r.authorityId = :authorityId")
    Optional<Report> findByPublicReferenceAndAuthorityIdForUpdate(
            @Param("publicReference") String publicReference,
            @Param("authorityId") Long authorityId);
}

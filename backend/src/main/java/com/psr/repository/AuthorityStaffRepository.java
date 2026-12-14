package com.psr.repository;

import com.psr.entity.AuthorityStaff;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repository for AuthorityStaff entities.
 */
@Repository
public interface AuthorityStaffRepository extends JpaRepository<AuthorityStaff, Long> {
    Optional<AuthorityStaff> findByUsername(String username);
}

package com.caresure.repository;

import com.caresure.entity.Policy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PolicyRepository extends JpaRepository<Policy, String> {

    Optional<Policy> findByPolicyNumber(String policyNumber);

    @Query("SELECT p FROM Policy p WHERE p.primaryHolder.id = :memberId")
    Page<Policy> findByPrimaryHolderId(@Param("memberId") String memberId, Pageable pageable);

    Page<Policy> findByStatus(Policy.PolicyStatus status, Pageable pageable);

    @Query("SELECT p FROM Policy p WHERE p.primaryHolder.id = :memberId AND p.status = :status")
    Page<Policy> findByMemberIdAndStatus(@Param("memberId") String memberId,
            @Param("status") Policy.PolicyStatus status,
            Pageable pageable);
}

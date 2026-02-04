package com.caresure.repository;

import com.caresure.entity.Claim;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ClaimRepository extends JpaRepository<Claim, String> {

    Optional<Claim> findByClaimNumber(String claimNumber);

    Page<Claim> findByPolicyId(String policyId, Pageable pageable);

    Page<Claim> findByMemberId(String memberId, Pageable pageable);

    Page<Claim> findByStatus(Claim.ClaimStatus status, Pageable pageable);

    Page<Claim> findByPolicyIdAndStatus(String policyId, Claim.ClaimStatus status, Pageable pageable);
}

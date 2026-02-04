package com.caresure.service;

import com.caresure.dto.ClaimDTO;
import com.caresure.dto.PageResponse;
import com.caresure.entity.*;
import com.caresure.repository.ClaimRepository;
import com.caresure.repository.MemberRepository;
import com.caresure.repository.PolicyRepository;
import com.caresure.repository.ProviderRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ClaimService {

    private final ClaimRepository claimRepository;
    private final PolicyRepository policyRepository;
    private final MemberRepository memberRepository;
    private final ProviderRepository providerRepository;

    @Transactional
    public ClaimDTO.Response submitClaim(ClaimDTO.SubmitRequest request) {
        Policy policy = policyRepository.findById(request.getPolicyId())
                .orElseThrow(() -> new EntityNotFoundException("Policy not found"));

        Member member = memberRepository.findById(request.getMemberId())
                .orElseThrow(() -> new EntityNotFoundException("Member not found"));

        Provider provider = providerRepository.findById(request.getProviderId())
                .orElseThrow(() -> new EntityNotFoundException("Provider not found"));

        Claim claim = Claim.builder()
                .policy(policy)
                .member(member)
                .provider(provider)
                .status(Claim.ClaimStatus.SUBMITTED)
                .serviceDate(request.getServiceDate())
                .build();

        BigDecimal totalBilled = BigDecimal.ZERO;

        if (request.getLineItems() != null) {
            for (ClaimDTO.ClaimLineRequest lineRequest : request.getLineItems()) {
                ClaimLine line = ClaimLine.builder()
                        .procedureCode(lineRequest.getProcedureCode())
                        .diagnosisCode(lineRequest.getDiagnosisCode())
                        .description(lineRequest.getDescription())
                        .quantity(lineRequest.getQuantity() != null ? lineRequest.getQuantity() : 1)
                        .billedAmount(lineRequest.getBilledAmount())
                        .build();
                claim.addLineItem(line);
                if (lineRequest.getBilledAmount() != null) {
                    totalBilled = totalBilled.add(lineRequest.getBilledAmount());
                }
            }
        }

        claim.setTotalBilled(totalBilled);
        Claim savedClaim = claimRepository.save(claim);

        adjudicateClaim(savedClaim);

        return mapToResponse(claimRepository.save(savedClaim));
    }

    @Transactional(readOnly = true)
    public ClaimDTO.Response getClaim(String claimId) {
        Claim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new EntityNotFoundException("Claim not found"));
        return mapToResponse(claim);
    }

    @Transactional(readOnly = true)
    public PageResponse<ClaimDTO.Response> listClaims(String policyId, String memberId, Claim.ClaimStatus status,
            int page, int pageSize) {
        PageRequest pageRequest = PageRequest.of(page, pageSize);
        Page<Claim> claims;

        if (policyId != null && status != null) {
            claims = claimRepository.findByPolicyIdAndStatus(policyId, status, pageRequest);
        } else if (policyId != null) {
            claims = claimRepository.findByPolicyId(policyId, pageRequest);
        } else if (memberId != null) {
            claims = claimRepository.findByMemberId(memberId, pageRequest);
        } else if (status != null) {
            claims = claimRepository.findByStatus(status, pageRequest);
        } else {
            claims = claimRepository.findAll(pageRequest);
        }

        List<ClaimDTO.Response> content = claims.getContent().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());

        return PageResponse.<ClaimDTO.Response>builder()
                .content(content)
                .page(page)
                .pageSize(pageSize)
                .totalElements(claims.getTotalElements())
                .totalPages(claims.getTotalPages())
                .build();
    }

    @Transactional
    public ClaimDTO.EligibilityResponse checkEligibility(ClaimDTO.EligibilityRequest request) {
        Policy policy = policyRepository.findById(request.getPolicyId())
                .orElseThrow(() -> new EntityNotFoundException("Policy not found"));

        if (policy.getStatus() != Policy.PolicyStatus.ACTIVE) {
            return ClaimDTO.EligibilityResponse.builder()
                    .eligible(false)
                    .message("Policy is not active")
                    .denialReason(Claim.DenialReason.POLICY_INACTIVE)
                    .build();
        }

        LocalDate serviceDate = request.getServiceDate() != null ? request.getServiceDate() : LocalDate.now();
        if (serviceDate.isBefore(policy.getEffectiveDate()) || serviceDate.isAfter(policy.getExpiryDate())) {
            return ClaimDTO.EligibilityResponse.builder()
                    .eligible(false)
                    .message("Service date is outside policy coverage period")
                    .denialReason(Claim.DenialReason.POLICY_INACTIVE)
                    .build();
        }

        CoverageLimits limits = policy.getCoverageLimits();
        BigDecimal estimatedCoverage = limits.getAnnualMax()
                .multiply(BigDecimal.valueOf(100 - limits.getCopayPercentage()))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

        BigDecimal patientResponsibility = limits.getDeductible()
                .add(limits.getAnnualMax().multiply(BigDecimal.valueOf(limits.getCopayPercentage()))
                        .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP));

        return ClaimDTO.EligibilityResponse.builder()
                .eligible(true)
                .estimatedCoverage(estimatedCoverage)
                .patientResponsibility(patientResponsibility)
                .message("Member is eligible for coverage")
                .build();
    }

    private void adjudicateClaim(Claim claim) {
        Policy policy = claim.getPolicy();

        if (policy.getStatus() != Policy.PolicyStatus.ACTIVE) {
            claim.setStatus(Claim.ClaimStatus.DENIED);
            claim.setDenialReason(Claim.DenialReason.POLICY_INACTIVE);
            claim.setDenialNotes("Policy is not active at time of service");
            claim.setProcessedAt(LocalDateTime.now());
            return;
        }

        if (!claim.getProvider().isInNetwork()) {
            claim.setStatus(Claim.ClaimStatus.DENIED);
            claim.setDenialReason(Claim.DenialReason.OUT_OF_NETWORK);
            claim.setDenialNotes("Provider is out of network");
            claim.setProcessedAt(LocalDateTime.now());
            return;
        }

        CoverageLimits limits = policy.getCoverageLimits();
        BigDecimal totalBilled = claim.getTotalBilled();
        BigDecimal deductible = limits.getDeductible();
        int copayPercentage = limits.getCopayPercentage();

        BigDecimal afterDeductible = totalBilled.subtract(deductible);
        if (afterDeductible.compareTo(BigDecimal.ZERO) < 0) {
            afterDeductible = BigDecimal.ZERO;
        }

        BigDecimal insuranceShare = afterDeductible
                .multiply(BigDecimal.valueOf(100 - copayPercentage))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

        BigDecimal patientShare = totalBilled.subtract(insuranceShare);

        if (insuranceShare.compareTo(limits.getAnnualMax()) > 0) {
            insuranceShare = limits.getAnnualMax();
            patientShare = totalBilled.subtract(insuranceShare);
        }

        claim.setTotalApproved(insuranceShare);
        claim.setPatientResponsibility(patientShare);
        claim.setStatus(Claim.ClaimStatus.APPROVED);
        claim.setProcessedAt(LocalDateTime.now());

        for (ClaimLine line : claim.getLineItems()) {
            BigDecimal lineApproved = line.getBilledAmount()
                    .multiply(BigDecimal.valueOf(100 - copayPercentage))
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            line.setApprovedAmount(lineApproved);
            line.setAdjudicationNotes("Auto-adjudicated");
        }
    }

    private ClaimDTO.Response mapToResponse(Claim claim) {
        List<ClaimDTO.ClaimLineResponse> lineItems = claim.getLineItems().stream()
                .map(line -> ClaimDTO.ClaimLineResponse.builder()
                        .id(line.getId())
                        .procedureCode(line.getProcedureCode())
                        .diagnosisCode(line.getDiagnosisCode())
                        .description(line.getDescription())
                        .quantity(line.getQuantity())
                        .billedAmount(line.getBilledAmount())
                        .approvedAmount(line.getApprovedAmount())
                        .adjudicationNotes(line.getAdjudicationNotes())
                        .build())
                .collect(Collectors.toList());

        return ClaimDTO.Response.builder()
                .id(claim.getId())
                .claimNumber(claim.getClaimNumber())
                .policyId(claim.getPolicy().getId())
                .memberId(claim.getMember().getId())
                .providerId(claim.getProvider().getId())
                .status(claim.getStatus())
                .serviceDate(claim.getServiceDate())
                .submissionDate(claim.getSubmissionDate())
                .lineItems(lineItems)
                .totalBilled(claim.getTotalBilled())
                .totalApproved(claim.getTotalApproved())
                .patientResponsibility(claim.getPatientResponsibility())
                .denialReason(claim.getDenialReason())
                .denialNotes(claim.getDenialNotes())
                .processedAt(claim.getProcessedAt())
                .build();
    }
}

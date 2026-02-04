package com.caresure.service;

import com.caresure.dto.*;
import com.caresure.entity.*;
import com.caresure.repository.MemberRepository;
import com.caresure.repository.PolicyRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PolicyService {

    private final PolicyRepository policyRepository;
    private final MemberRepository memberRepository;

    @Transactional
    public PolicyDTO.Response createPolicy(PolicyDTO.CreateRequest request) {
        Member primaryHolder = mapToMemberEntity(request.getPrimaryHolder());
        primaryHolder.setRelationship(Member.RelationshipType.SELF);

        CoverageLimits limits = calculateCoverageLimits(request.getPlanType());
        BigDecimal premium = calculatePremium(request.getPlanType(), request.getDependents());

        Policy policy = Policy.builder()
                .planType(request.getPlanType())
                .status(Policy.PolicyStatus.PENDING_PAYMENT)
                .primaryHolder(primaryHolder)
                .effectiveDate(request.getEffectiveDate() != null ? request.getEffectiveDate() : LocalDate.now())
                .expiryDate(request.getEffectiveDate() != null ? request.getEffectiveDate().plusYears(1)
                        : LocalDate.now().plusYears(1))
                .premium(premium)
                .currency("USD")
                .coverageLimits(limits)
                .build();

        if (request.getDependents() != null) {
            request.getDependents().forEach(d -> {
                Member dependent = mapToMemberEntity(d);
                policy.addDependent(dependent);
            });
        }

        Policy savedPolicy = policyRepository.save(policy);
        return mapToResponse(savedPolicy);
    }

    @Transactional(readOnly = true)
    public PolicyDTO.Response getPolicy(String policyId) {
        Policy policy = policyRepository.findById(policyId)
                .orElseThrow(() -> new EntityNotFoundException("Policy not found: " + policyId));
        return mapToResponse(policy);
    }

    @Transactional(readOnly = true)
    public PageResponse<PolicyDTO.Response> listPolicies(String memberId, Policy.PolicyStatus status, int page,
            int pageSize) {
        PageRequest pageRequest = PageRequest.of(page, pageSize);
        Page<Policy> policies;

        if (memberId != null && status != null) {
            policies = policyRepository.findByMemberIdAndStatus(memberId, status, pageRequest);
        } else if (memberId != null) {
            policies = policyRepository.findByPrimaryHolderId(memberId, pageRequest);
        } else if (status != null) {
            policies = policyRepository.findByStatus(status, pageRequest);
        } else {
            policies = policyRepository.findAll(pageRequest);
        }

        List<PolicyDTO.Response> content = policies.getContent().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());

        return PageResponse.<PolicyDTO.Response>builder()
                .content(content)
                .page(page)
                .pageSize(pageSize)
                .totalElements(policies.getTotalElements())
                .totalPages(policies.getTotalPages())
                .build();
    }

    @Transactional
    public PolicyDTO.Response updatePolicy(String policyId, PolicyDTO.UpdateRequest request) {
        Policy policy = policyRepository.findById(policyId)
                .orElseThrow(() -> new EntityNotFoundException("Policy not found: " + policyId));

        if (request.getPlanType() != null) {
            policy.setPlanType(request.getPlanType());
            policy.setCoverageLimits(calculateCoverageLimits(request.getPlanType()));
            policy.setPremium(calculatePremium(request.getPlanType(), null));
        }

        return mapToResponse(policyRepository.save(policy));
    }

    @Transactional
    public void cancelPolicy(String policyId, String reason) {
        Policy policy = policyRepository.findById(policyId)
                .orElseThrow(() -> new EntityNotFoundException("Policy not found: " + policyId));
        policy.setStatus(Policy.PolicyStatus.CANCELLED);
        policyRepository.save(policy);
    }

    @Transactional
    public PolicyDTO.Response addDependent(String policyId, MemberDTO dependentDTO) {
        Policy policy = policyRepository.findById(policyId)
                .orElseThrow(() -> new EntityNotFoundException("Policy not found: " + policyId));

        Member dependent = mapToMemberEntity(dependentDTO);
        policy.addDependent(dependent);

        policy.setPremium(calculatePremium(policy.getPlanType(), policy.getDependents().stream()
                .map(this::mapToMemberDTO)
                .collect(Collectors.toList())));

        return mapToResponse(policyRepository.save(policy));
    }

    @Transactional
    public void removeDependent(String policyId, String memberId) {
        Policy policy = policyRepository.findById(policyId)
                .orElseThrow(() -> new EntityNotFoundException("Policy not found: " + policyId));

        Member dependent = policy.getDependents().stream()
                .filter(d -> d.getId().equals(memberId))
                .findFirst()
                .orElseThrow(() -> new EntityNotFoundException("Dependent not found: " + memberId));

        policy.removeDependent(dependent);
        memberRepository.delete(dependent);
        policyRepository.save(policy);
    }

    private CoverageLimits calculateCoverageLimits(Policy.PlanType planType) {
        return switch (planType) {
            case BRONZE -> CoverageLimits.builder()
                    .annualMax(new BigDecimal("50000"))
                    .lifetimeMax(new BigDecimal("500000"))
                    .deductible(new BigDecimal("5000"))
                    .copayPercentage(40)
                    .hospitalizationLimit(new BigDecimal("25000"))
                    .outpatientLimit(new BigDecimal("5000"))
                    .pharmacyLimit(new BigDecimal("2000"))
                    .dentalLimit(new BigDecimal("1000"))
                    .visionLimit(new BigDecimal("500"))
                    .build();
            case SILVER -> CoverageLimits.builder()
                    .annualMax(new BigDecimal("100000"))
                    .lifetimeMax(new BigDecimal("1000000"))
                    .deductible(new BigDecimal("2500"))
                    .copayPercentage(30)
                    .hospitalizationLimit(new BigDecimal("50000"))
                    .outpatientLimit(new BigDecimal("10000"))
                    .pharmacyLimit(new BigDecimal("5000"))
                    .dentalLimit(new BigDecimal("2000"))
                    .visionLimit(new BigDecimal("1000"))
                    .build();
            case GOLD -> CoverageLimits.builder()
                    .annualMax(new BigDecimal("250000"))
                    .lifetimeMax(new BigDecimal("2500000"))
                    .deductible(new BigDecimal("1000"))
                    .copayPercentage(20)
                    .hospitalizationLimit(new BigDecimal("150000"))
                    .outpatientLimit(new BigDecimal("25000"))
                    .pharmacyLimit(new BigDecimal("10000"))
                    .dentalLimit(new BigDecimal("5000"))
                    .visionLimit(new BigDecimal("2000"))
                    .build();
            case PLATINUM -> CoverageLimits.builder()
                    .annualMax(new BigDecimal("500000"))
                    .lifetimeMax(new BigDecimal("5000000"))
                    .deductible(new BigDecimal("500"))
                    .copayPercentage(10)
                    .hospitalizationLimit(new BigDecimal("350000"))
                    .outpatientLimit(new BigDecimal("50000"))
                    .pharmacyLimit(new BigDecimal("25000"))
                    .dentalLimit(new BigDecimal("10000"))
                    .visionLimit(new BigDecimal("5000"))
                    .build();
        };
    }

    private BigDecimal calculatePremium(Policy.PlanType planType, List<MemberDTO> dependents) {
        BigDecimal basePremium = switch (planType) {
            case BRONZE -> new BigDecimal("150");
            case SILVER -> new BigDecimal("300");
            case GOLD -> new BigDecimal("500");
            case PLATINUM -> new BigDecimal("800");
        };

        int dependentCount = dependents != null ? dependents.size() : 0;
        BigDecimal dependentMultiplier = new BigDecimal("0.5");

        return basePremium.add(basePremium.multiply(dependentMultiplier).multiply(new BigDecimal(dependentCount)));
    }

    private Member mapToMemberEntity(MemberDTO dto) {
        Address address = null;
        if (dto.getAddress() != null) {
            address = Address.builder()
                    .line1(dto.getAddress().getLine1())
                    .line2(dto.getAddress().getLine2())
                    .city(dto.getAddress().getCity())
                    .state(dto.getAddress().getState())
                    .postalCode(dto.getAddress().getPostalCode())
                    .country(dto.getAddress().getCountry())
                    .build();
        }

        return Member.builder()
                .firstName(dto.getFirstName())
                .lastName(dto.getLastName())
                .email(dto.getEmail())
                .phone(dto.getPhone())
                .dateOfBirth(dto.getDateOfBirth())
                .gender(dto.getGender())
                .relationship(dto.getRelationship())
                .address(address)
                .build();
    }

    private MemberDTO mapToMemberDTO(Member member) {
        AddressDTO addressDTO = null;
        if (member.getAddress() != null) {
            addressDTO = AddressDTO.builder()
                    .line1(member.getAddress().getLine1())
                    .line2(member.getAddress().getLine2())
                    .city(member.getAddress().getCity())
                    .state(member.getAddress().getState())
                    .postalCode(member.getAddress().getPostalCode())
                    .country(member.getAddress().getCountry())
                    .build();
        }

        return MemberDTO.builder()
                .id(member.getId())
                .firstName(member.getFirstName())
                .lastName(member.getLastName())
                .email(member.getEmail())
                .phone(member.getPhone())
                .dateOfBirth(member.getDateOfBirth())
                .gender(member.getGender())
                .relationship(member.getRelationship())
                .address(addressDTO)
                .build();
    }

    private PolicyDTO.Response mapToResponse(Policy policy) {
        return PolicyDTO.Response.builder()
                .id(policy.getId())
                .policyNumber(policy.getPolicyNumber())
                .planType(policy.getPlanType())
                .status(policy.getStatus())
                .primaryHolder(mapToMemberDTO(policy.getPrimaryHolder()))
                .dependents(policy.getDependents().stream().map(this::mapToMemberDTO).collect(Collectors.toList()))
                .effectiveDate(policy.getEffectiveDate())
                .expiryDate(policy.getExpiryDate())
                .premium(policy.getPremium())
                .currency(policy.getCurrency())
                .coverageLimits(mapToCoverageLimitsDTO(policy.getCoverageLimits()))
                .build();
    }

    private CoverageLimitsDTO mapToCoverageLimitsDTO(CoverageLimits limits) {
        if (limits == null)
            return null;
        return CoverageLimitsDTO.builder()
                .annualMax(limits.getAnnualMax())
                .lifetimeMax(limits.getLifetimeMax())
                .deductible(limits.getDeductible())
                .copayPercentage(limits.getCopayPercentage())
                .hospitalizationLimit(limits.getHospitalizationLimit())
                .outpatientLimit(limits.getOutpatientLimit())
                .pharmacyLimit(limits.getPharmacyLimit())
                .dentalLimit(limits.getDentalLimit())
                .visionLimit(limits.getVisionLimit())
                .build();
    }
}

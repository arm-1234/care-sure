package com.caresure.dto;

import com.caresure.entity.Policy;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class PolicyDTO {

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CreateRequest {
        @NotNull(message = "Plan type is required")
        private Policy.PlanType planType;

        @NotNull(message = "Primary holder is required")
        @Valid
        private MemberDTO primaryHolder;

        private List<@Valid MemberDTO> dependents;

        private LocalDate effectiveDate;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class UpdateRequest {
        private Policy.PlanType planType;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class Response {
        private String id;
        private String policyNumber;
        private Policy.PlanType planType;
        private Policy.PolicyStatus status;
        private MemberDTO primaryHolder;
        private List<MemberDTO> dependents;
        private LocalDate effectiveDate;
        private LocalDate expiryDate;
        private BigDecimal premium;
        private String currency;
        private CoverageLimitsDTO coverageLimits;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CoverageSummary {
        private String policyId;
        private Policy.PlanType planType;
        private CoverageLimitsDTO limits;
        private BigDecimal usedAmount;
        private BigDecimal remainingAmount;
    }
}

package com.caresure.dto;

import com.caresure.entity.Claim;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class ClaimDTO {

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SubmitRequest {
        @NotBlank(message = "Policy ID is required")
        private String policyId;

        @NotBlank(message = "Member ID is required")
        private String memberId;

        @NotBlank(message = "Provider ID is required")
        private String providerId;

        @NotNull(message = "Service date is required")
        private LocalDate serviceDate;

        private List<ClaimLineRequest> lineItems;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ClaimLineRequest {
        @NotBlank(message = "Procedure code is required")
        private String procedureCode;

        private String diagnosisCode;
        private String description;
        private Integer quantity;
        private BigDecimal billedAmount;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class Response {
        private String id;
        private String claimNumber;
        private String policyId;
        private String memberId;
        private String providerId;
        private Claim.ClaimStatus status;
        private LocalDate serviceDate;
        private LocalDateTime submissionDate;
        private List<ClaimLineResponse> lineItems;
        private BigDecimal totalBilled;
        private BigDecimal totalApproved;
        private BigDecimal patientResponsibility;
        private Claim.DenialReason denialReason;
        private String denialNotes;
        private LocalDateTime processedAt;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ClaimLineResponse {
        private String id;
        private String procedureCode;
        private String diagnosisCode;
        private String description;
        private Integer quantity;
        private BigDecimal billedAmount;
        private BigDecimal approvedAmount;
        private String adjudicationNotes;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class EligibilityRequest {
        @NotBlank(message = "Policy ID is required")
        private String policyId;

        @NotBlank(message = "Member ID is required")
        private String memberId;

        @NotBlank(message = "Procedure code is required")
        private String procedureCode;

        private LocalDate serviceDate;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class EligibilityResponse {
        private boolean eligible;
        private BigDecimal estimatedCoverage;
        private BigDecimal patientResponsibility;
        private String message;
        private Claim.DenialReason denialReason;
    }
}

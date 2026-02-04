package com.caresure.grpc;

import com.caresure.dto.ClaimDTO;
import com.caresure.entity.Claim;
import com.caresure.proto.v1.common.ClaimStatus;
import com.caresure.proto.v1.common.DenialReason;
import com.caresure.proto.v1.common.MoneyAmount;
import com.caresure.proto.v1.service.*;
import com.caresure.service.ClaimService;
import io.grpc.stub.StreamObserver;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.server.service.GrpcService;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@GrpcService
public class ClaimGrpcServiceImpl extends ClaimServiceGrpc.ClaimServiceImplBase {

    private final ClaimService claimService;

    @Autowired
    public ClaimGrpcServiceImpl(ClaimService claimService) {
        this.claimService = claimService;
    }

    @Override
    public void submitClaim(SubmitClaimRequest request, StreamObserver<SubmitClaimResponse> responseObserver) {
        log.info("gRPC: Received claim submission for policy: {}", request.getPolicyId());

        try {
            List<ClaimDTO.ClaimLineRequest> lineItems = request.getLineItemsList().stream()
                    .map(line -> ClaimDTO.ClaimLineRequest.builder()
                            .procedureCode(line.getProcedureCode())
                            .diagnosisCode(line.getDiagnosisCode())
                            .description(line.getDescription())
                            .quantity(line.getQuantity())
                            .billedAmount(centsToDecimal(line.getBilledAmount()))
                            .build())
                    .collect(Collectors.toList());

            LocalDate serviceDate = request.hasServiceDate()
                    ? Instant.ofEpochSecond(request.getServiceDate().getSeconds())
                            .atZone(ZoneId.systemDefault()).toLocalDate()
                    : LocalDate.now();

            ClaimDTO.SubmitRequest submitRequest = ClaimDTO.SubmitRequest.builder()
                    .policyId(request.getPolicyId())
                    .memberId(request.getMemberId())
                    .providerId(request.getProviderId())
                    .serviceDate(serviceDate)
                    .lineItems(lineItems)
                    .build();

            ClaimDTO.Response response = claimService.submitClaim(submitRequest);

            com.caresure.proto.v1.common.Claim protoClaim = mapToProtoClaim(response);

            SubmitClaimResponse grpcResponse = SubmitClaimResponse.newBuilder()
                    .setClaim(protoClaim)
                    .build();

            responseObserver.onNext(grpcResponse);
            responseObserver.onCompleted();
            log.info("gRPC: Claim submitted successfully: {}", response.getClaimNumber());

        } catch (Exception e) {
            log.error("gRPC: Error submitting claim", e);
            responseObserver.onError(io.grpc.Status.INTERNAL
                    .withDescription(e.getMessage())
                    .asRuntimeException());
        }
    }

    @Override
    public void getClaim(GetClaimRequest request, StreamObserver<GetClaimResponse> responseObserver) {
        log.info("gRPC: Getting claim: {}", request.getClaimId());

        try {
            ClaimDTO.Response response = claimService.getClaim(request.getClaimId());

            GetClaimResponse grpcResponse = GetClaimResponse.newBuilder()
                    .setClaim(mapToProtoClaim(response))
                    .build();

            responseObserver.onNext(grpcResponse);
            responseObserver.onCompleted();

        } catch (Exception e) {
            log.error("gRPC: Error getting claim", e);
            responseObserver.onError(io.grpc.Status.NOT_FOUND
                    .withDescription(e.getMessage())
                    .asRuntimeException());
        }
    }

    @Override
    public void checkEligibility(CheckEligibilityRequest request,
            StreamObserver<CheckEligibilityResponse> responseObserver) {
        log.info("gRPC: Checking eligibility for policy: {}", request.getPolicyId());

        try {
            LocalDate serviceDate = request.hasServiceDate()
                    ? Instant.ofEpochSecond(request.getServiceDate().getSeconds())
                            .atZone(ZoneId.systemDefault()).toLocalDate()
                    : null;

            ClaimDTO.EligibilityRequest eligibilityRequest = ClaimDTO.EligibilityRequest.builder()
                    .policyId(request.getPolicyId())
                    .memberId(request.getMemberId())
                    .procedureCode(request.getProcedureCode())
                    .serviceDate(serviceDate)
                    .build();

            ClaimDTO.EligibilityResponse response = claimService.checkEligibility(eligibilityRequest);

            CheckEligibilityResponse.Builder responseBuilder = CheckEligibilityResponse.newBuilder()
                    .setIsEligible(response.isEligible())
                    .setMessage(response.getMessage() != null ? response.getMessage() : "");

            if (response.getEstimatedCoverage() != null) {
                responseBuilder.setEstimatedCoverage(decimalToCents(response.getEstimatedCoverage()));
            }
            if (response.getPatientResponsibility() != null) {
                responseBuilder.setPatientResponsibility(decimalToCents(response.getPatientResponsibility()));
            }
            if (response.getDenialReason() != null) {
                responseBuilder.setDenialReason(mapDenialReason(response.getDenialReason()));
            }

            responseObserver.onNext(responseBuilder.build());
            responseObserver.onCompleted();

        } catch (Exception e) {
            log.error("gRPC: Error checking eligibility", e);
            responseObserver.onError(io.grpc.Status.INTERNAL
                    .withDescription(e.getMessage())
                    .asRuntimeException());
        }
    }

    private com.caresure.proto.v1.common.Claim mapToProtoClaim(ClaimDTO.Response response) {
        com.caresure.proto.v1.common.Claim.Builder builder = com.caresure.proto.v1.common.Claim.newBuilder()
                .setClaimId(response.getId())
                .setClaimNumber(response.getClaimNumber())
                .setPolicyId(response.getPolicyId())
                .setMemberId(response.getMemberId())
                .setProviderId(response.getProviderId())
                .setStatus(mapClaimStatus(response.getStatus()));

        if (response.getTotalBilled() != null) {
            builder.setTotalBilled(decimalToCents(response.getTotalBilled()));
        }
        if (response.getTotalApproved() != null) {
            builder.setTotalApproved(decimalToCents(response.getTotalApproved()));
        }
        if (response.getPatientResponsibility() != null) {
            builder.setPatientResponsibility(decimalToCents(response.getPatientResponsibility()));
        }
        if (response.getDenialReason() != null) {
            builder.setDenialReason(mapDenialReason(response.getDenialReason()));
        }
        if (response.getDenialNotes() != null) {
            builder.setDenialNotes(response.getDenialNotes());
        }

        return builder.build();
    }

    private ClaimStatus mapClaimStatus(Claim.ClaimStatus status) {
        return switch (status) {
            case SUBMITTED -> ClaimStatus.CLAIM_STATUS_SUBMITTED;
            case UNDER_REVIEW -> ClaimStatus.CLAIM_STATUS_UNDER_REVIEW;
            case PENDING_INFO -> ClaimStatus.CLAIM_STATUS_PENDING_INFO;
            case APPROVED -> ClaimStatus.CLAIM_STATUS_APPROVED;
            case PARTIALLY_APPROVED -> ClaimStatus.CLAIM_STATUS_PARTIALLY_APPROVED;
            case DENIED -> ClaimStatus.CLAIM_STATUS_DENIED;
            case PAID -> ClaimStatus.CLAIM_STATUS_PAID;
            case APPEALED -> ClaimStatus.CLAIM_STATUS_APPEALED;
        };
    }

    private DenialReason mapDenialReason(Claim.DenialReason reason) {
        return switch (reason) {
            case POLICY_INACTIVE -> DenialReason.DENIAL_REASON_POLICY_INACTIVE;
            case OUT_OF_NETWORK -> DenialReason.DENIAL_REASON_OUT_OF_NETWORK;
            case LIMIT_EXCEEDED -> DenialReason.DENIAL_REASON_LIMIT_EXCEEDED;
            case PRE_EXISTING -> DenialReason.DENIAL_REASON_PRE_EXISTING;
            case NOT_COVERED -> DenialReason.DENIAL_REASON_NOT_COVERED;
            case DUPLICATE -> DenialReason.DENIAL_REASON_DUPLICATE;
            case WAITING_PERIOD -> DenialReason.DENIAL_REASON_WAITING_PERIOD;
            case NO_PRIOR_AUTH -> DenialReason.DENIAL_REASON_NO_PRIOR_AUTH;
        };
    }

    private MoneyAmount decimalToCents(BigDecimal amount) {
        return MoneyAmount.newBuilder()
                .setAmountCents(amount.multiply(BigDecimal.valueOf(100)).longValue())
                .setCurrency("USD")
                .build();
    }

    private BigDecimal centsToDecimal(MoneyAmount money) {
        return BigDecimal.valueOf(money.getAmountCents()).divide(BigDecimal.valueOf(100));
    }
}

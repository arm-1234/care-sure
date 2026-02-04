package com.caresure.controller;

import com.caresure.dto.ClaimDTO;
import com.caresure.dto.PageResponse;
import com.caresure.entity.Claim;
import com.caresure.service.ClaimService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/claims")
@RequiredArgsConstructor
public class ClaimController {

    private final ClaimService claimService;

    @PostMapping
    public ResponseEntity<ClaimDTO.Response> submitClaim(@Valid @RequestBody ClaimDTO.SubmitRequest request) {
        ClaimDTO.Response response = claimService.submitClaim(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{claimId}")
    public ResponseEntity<ClaimDTO.Response> getClaim(@PathVariable String claimId) {
        return ResponseEntity.ok(claimService.getClaim(claimId));
    }

    @GetMapping
    public ResponseEntity<PageResponse<ClaimDTO.Response>> listClaims(
            @RequestParam(required = false) String policyId,
            @RequestParam(required = false) String memberId,
            @RequestParam(required = false) Claim.ClaimStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int pageSize) {
        return ResponseEntity.ok(claimService.listClaims(policyId, memberId, status, page, pageSize));
    }

    @PostMapping("/eligibility")
    public ResponseEntity<ClaimDTO.EligibilityResponse> checkEligibility(
            @Valid @RequestBody ClaimDTO.EligibilityRequest request) {
        return ResponseEntity.ok(claimService.checkEligibility(request));
    }
}

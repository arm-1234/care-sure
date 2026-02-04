package com.caresure.controller;

import com.caresure.dto.*;
import com.caresure.entity.Policy;
import com.caresure.service.PolicyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/policies")
@RequiredArgsConstructor
public class PolicyController {

    private final PolicyService policyService;

    @PostMapping
    public ResponseEntity<PolicyDTO.Response> createPolicy(@Valid @RequestBody PolicyDTO.CreateRequest request) {
        PolicyDTO.Response response = policyService.createPolicy(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{policyId}")
    public ResponseEntity<PolicyDTO.Response> getPolicy(@PathVariable String policyId) {
        return ResponseEntity.ok(policyService.getPolicy(policyId));
    }

    @GetMapping
    public ResponseEntity<PageResponse<PolicyDTO.Response>> listPolicies(
            @RequestParam(required = false) String memberId,
            @RequestParam(required = false) Policy.PolicyStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int pageSize) {
        return ResponseEntity.ok(policyService.listPolicies(memberId, status, page, pageSize));
    }

    @PutMapping("/{policyId}")
    public ResponseEntity<PolicyDTO.Response> updatePolicy(
            @PathVariable String policyId,
            @Valid @RequestBody PolicyDTO.UpdateRequest request) {
        return ResponseEntity.ok(policyService.updatePolicy(policyId, request));
    }

    @DeleteMapping("/{policyId}")
    public ResponseEntity<Void> cancelPolicy(
            @PathVariable String policyId,
            @RequestParam(required = false) String reason) {
        policyService.cancelPolicy(policyId, reason);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{policyId}/dependents")
    public ResponseEntity<PolicyDTO.Response> addDependent(
            @PathVariable String policyId,
            @Valid @RequestBody MemberDTO dependent) {
        return ResponseEntity.status(HttpStatus.CREATED).body(policyService.addDependent(policyId, dependent));
    }

    @DeleteMapping("/{policyId}/dependents/{memberId}")
    public ResponseEntity<Void> removeDependent(
            @PathVariable String policyId,
            @PathVariable String memberId) {
        policyService.removeDependent(policyId, memberId);
        return ResponseEntity.noContent().build();
    }
}

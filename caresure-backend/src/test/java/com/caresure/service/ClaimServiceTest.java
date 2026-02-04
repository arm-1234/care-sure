package com.caresure.service;

import com.caresure.dto.ClaimDTO;
import com.caresure.entity.*;
import com.caresure.repository.ClaimRepository;
import com.caresure.repository.MemberRepository;
import com.caresure.repository.PolicyRepository;
import com.caresure.repository.ProviderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ClaimService Tests")
class ClaimServiceTest {

        @Mock
        private ClaimRepository claimRepository;

        @Mock
        private PolicyRepository policyRepository;

        @Mock
        private MemberRepository memberRepository;

        @Mock
        private ProviderRepository providerRepository;

        @InjectMocks
        private ClaimService claimService;

        private Policy activePolicy;
        private Policy inactivePolicy;
        private Provider inNetworkProvider;
        private Provider outOfNetworkProvider;
        private Member primaryMember;

        @BeforeEach
        void setUp() {
                // Setup primary member
                primaryMember = Member.builder()
                                .id("member-123")
                                .firstName("John")
                                .lastName("Doe")
                                .email("john@example.com")
                                .build();

                // Setup active policy
                activePolicy = Policy.builder()
                                .id("policy-123")
                                .policyNumber("POL-123")
                                .planType(Policy.PlanType.GOLD)
                                .status(Policy.PolicyStatus.ACTIVE)
                                .primaryHolder(primaryMember)
                                .effectiveDate(LocalDate.now().minusMonths(1))
                                .expiryDate(LocalDate.now().plusYears(1))
                                .coverageLimits(CoverageLimits.builder()
                                                .annualMax(new BigDecimal("250000"))
                                                .deductible(new BigDecimal("1000"))
                                                .copayPercentage(20)
                                                .build())
                                .build();

                // Setup inactive policy
                inactivePolicy = Policy.builder()
                                .id("policy-456")
                                .policyNumber("POL-456")
                                .planType(Policy.PlanType.SILVER)
                                .status(Policy.PolicyStatus.PENDING_PAYMENT)
                                .primaryHolder(primaryMember)
                                .build();

                // Setup in-network provider
                inNetworkProvider = Provider.builder()
                                .id("provider-123")
                                .name("City Hospital")
                                .npiNumber("1234567890")
                                .type(Provider.ProviderType.HOSPITAL)
                                .inNetwork(true)
                                .active(true)
                                .build();

                // Setup out-of-network provider
                outOfNetworkProvider = Provider.builder()
                                .id("provider-456")
                                .name("Private Clinic")
                                .npiNumber("0987654321")
                                .type(Provider.ProviderType.CLINIC)
                                .inNetwork(false)
                                .active(true)
                                .build();
        }

        @Nested
        @DisplayName("Eligibility Check Tests")
        class EligibilityCheckTests {

                @Test
                @DisplayName("Should return eligible for active policy")
                void shouldReturnEligibleForActivePolicy() {
                        // Given
                        when(policyRepository.findById("policy-123")).thenReturn(Optional.of(activePolicy));

                        ClaimDTO.EligibilityRequest request = ClaimDTO.EligibilityRequest.builder()
                                        .policyId("policy-123")
                                        .memberId("member-123")
                                        .procedureCode("99213")
                                        .serviceDate(LocalDate.now())
                                        .build();

                        // When
                        ClaimDTO.EligibilityResponse response = claimService.checkEligibility(request);

                        // Then
                        assertThat(response.isEligible()).isTrue();
                        assertThat(response.getEstimatedCoverage()).isNotNull();
                        assertThat(response.getMessage()).contains("eligible");
                }

                @Test
                @DisplayName("Should return not eligible for inactive policy")
                void shouldReturnNotEligibleForInactivePolicy() {
                        // Given
                        when(policyRepository.findById("policy-456")).thenReturn(Optional.of(inactivePolicy));

                        ClaimDTO.EligibilityRequest request = ClaimDTO.EligibilityRequest.builder()
                                        .policyId("policy-456")
                                        .memberId("member-123")
                                        .procedureCode("99213")
                                        .build();

                        // When
                        ClaimDTO.EligibilityResponse response = claimService.checkEligibility(request);

                        // Then
                        assertThat(response.isEligible()).isFalse();
                        assertThat(response.getDenialReason()).isEqualTo(Claim.DenialReason.POLICY_INACTIVE);
                        assertThat(response.getMessage()).contains("not active");
                }

                @Test
                @DisplayName("Should throw exception for non-existent policy")
                void shouldThrowExceptionForNonExistentPolicy() {
                        // Given
                        when(policyRepository.findById("non-existent")).thenReturn(Optional.empty());

                        ClaimDTO.EligibilityRequest request = ClaimDTO.EligibilityRequest.builder()
                                        .policyId("non-existent")
                                        .memberId("member-123")
                                        .procedureCode("99213")
                                        .build();

                        // When/Then
                        assertThatThrownBy(() -> claimService.checkEligibility(request))
                                        .isInstanceOf(RuntimeException.class);
                }
        }

        @Nested
        @DisplayName("Claim Submission Tests")
        class ClaimSubmissionTests {

                @Test
                @DisplayName("Should deny claim for inactive policy")
                void shouldDenyClaimForInactivePolicy() {
                        // Given
                        when(policyRepository.findById("policy-456")).thenReturn(Optional.of(inactivePolicy));
                        when(memberRepository.findById("member-123")).thenReturn(Optional.of(primaryMember));
                        when(providerRepository.findById("provider-123")).thenReturn(Optional.of(inNetworkProvider));
                        when(claimRepository.save(any(Claim.class))).thenAnswer(i -> i.getArgument(0));

                        ClaimDTO.SubmitRequest request = ClaimDTO.SubmitRequest.builder()
                                        .policyId("policy-456")
                                        .memberId("member-123")
                                        .providerId("provider-123")
                                        .serviceDate(LocalDate.now())
                                        .lineItems(List.of(
                                                        ClaimDTO.ClaimLineRequest.builder()
                                                                        .procedureCode("99213")
                                                                        .diagnosisCode("J06.9")
                                                                        .description("Office Visit")
                                                                        .quantity(1)
                                                                        .billedAmount(new BigDecimal("150.00"))
                                                                        .build()))
                                        .build();

                        // When
                        ClaimDTO.Response response = claimService.submitClaim(request);

                        // Then
                        assertThat(response.getStatus()).isEqualTo(Claim.ClaimStatus.DENIED);
                        assertThat(response.getDenialReason()).isEqualTo(Claim.DenialReason.POLICY_INACTIVE);
                }

                @Test
                @DisplayName("Should deny claim for out-of-network provider")
                void shouldDenyClaimForOutOfNetworkProvider() {
                        // Given
                        when(policyRepository.findById("policy-123")).thenReturn(Optional.of(activePolicy));
                        when(memberRepository.findById("member-123")).thenReturn(Optional.of(primaryMember));
                        when(providerRepository.findById("provider-456")).thenReturn(Optional.of(outOfNetworkProvider));
                        when(claimRepository.save(any(Claim.class))).thenAnswer(i -> i.getArgument(0));

                        ClaimDTO.SubmitRequest request = ClaimDTO.SubmitRequest.builder()
                                        .policyId("policy-123")
                                        .memberId("member-123")
                                        .providerId("provider-456")
                                        .serviceDate(LocalDate.now())
                                        .lineItems(List.of(
                                                        ClaimDTO.ClaimLineRequest.builder()
                                                                        .procedureCode("99213")
                                                                        .billedAmount(new BigDecimal("150.00"))
                                                                        .quantity(1)
                                                                        .build()))
                                        .build();

                        // When
                        ClaimDTO.Response response = claimService.submitClaim(request);

                        // Then
                        assertThat(response.getStatus()).isEqualTo(Claim.ClaimStatus.DENIED);
                        assertThat(response.getDenialReason()).isEqualTo(Claim.DenialReason.OUT_OF_NETWORK);
                }

                @Test
                @DisplayName("Should approve claim for active policy with in-network provider")
                void shouldApproveClaimForValidRequest() {
                        // Given
                        when(policyRepository.findById("policy-123")).thenReturn(Optional.of(activePolicy));
                        when(memberRepository.findById("member-123")).thenReturn(Optional.of(primaryMember));
                        when(providerRepository.findById("provider-123")).thenReturn(Optional.of(inNetworkProvider));
                        when(claimRepository.save(any(Claim.class))).thenAnswer(i -> {
                                Claim claim = i.getArgument(0);
                                claim.setId("claim-123");
                                claim.setClaimNumber("CLM-123");
                                return claim;
                        });

                        ClaimDTO.SubmitRequest request = ClaimDTO.SubmitRequest.builder()
                                        .policyId("policy-123")
                                        .memberId("member-123")
                                        .providerId("provider-123")
                                        .serviceDate(LocalDate.now())
                                        .lineItems(List.of(
                                                        ClaimDTO.ClaimLineRequest.builder()
                                                                        .procedureCode("99213")
                                                                        .diagnosisCode("J06.9")
                                                                        .description("Office Visit")
                                                                        .quantity(1)
                                                                        .billedAmount(new BigDecimal("150.00"))
                                                                        .build()))
                                        .build();

                        // When
                        ClaimDTO.Response response = claimService.submitClaim(request);

                        // Then
                        assertThat(response.getStatus()).isEqualTo(Claim.ClaimStatus.APPROVED);
                        assertThat(response.getTotalBilled()).isEqualByComparingTo(new BigDecimal("150.00"));
                        assertThat(response.getTotalApproved()).isNotNull();
                        assertThat(response.getPatientResponsibility()).isNotNull();
                        verify(claimRepository, times(2)).save(any(Claim.class)); // Initial save + adjudication save
                }
        }

        @Nested
        @DisplayName("Get Claim Tests")
        class GetClaimTests {

                @Test
                @DisplayName("Should return claim by ID")
                void shouldReturnClaimById() {
                        // Given
                        Claim claim = Claim.builder()
                                        .id("claim-123")
                                        .claimNumber("CLM-123")
                                        .policy(activePolicy)
                                        .member(primaryMember)
                                        .provider(inNetworkProvider)
                                        .status(Claim.ClaimStatus.APPROVED)
                                        .serviceDate(LocalDate.now())
                                        .totalBilled(new BigDecimal("500.00"))
                                        .totalApproved(new BigDecimal("400.00"))
                                        .build();

                        when(claimRepository.findById("claim-123")).thenReturn(Optional.of(claim));

                        // When
                        ClaimDTO.Response response = claimService.getClaim("claim-123");

                        // Then
                        assertThat(response.getId()).isEqualTo("claim-123");
                        assertThat(response.getClaimNumber()).isEqualTo("CLM-123");
                        assertThat(response.getStatus()).isEqualTo(Claim.ClaimStatus.APPROVED);
                }

                @Test
                @DisplayName("Should throw exception for non-existent claim")
                void shouldThrowExceptionForNonExistentClaim() {
                        // Given
                        when(claimRepository.findById("non-existent")).thenReturn(Optional.empty());

                        // When/Then
                        assertThatThrownBy(() -> claimService.getClaim("non-existent"))
                                        .isInstanceOf(RuntimeException.class);
                }
        }
}

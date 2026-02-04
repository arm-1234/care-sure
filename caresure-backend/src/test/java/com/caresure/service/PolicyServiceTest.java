package com.caresure.service;

import com.caresure.dto.MemberDTO;
import com.caresure.dto.PolicyDTO;
import com.caresure.entity.CoverageLimits;
import com.caresure.entity.Member;
import com.caresure.entity.Policy;
import com.caresure.repository.MemberRepository;
import com.caresure.repository.PolicyRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("PolicyService Tests")
class PolicyServiceTest {

    @Mock
    private PolicyRepository policyRepository;

    @Mock
    private MemberRepository memberRepository;

    @InjectMocks
    private PolicyService policyService;

    private Policy samplePolicy;
    private Member primaryMember;

    @BeforeEach
    void setUp() {
        primaryMember = Member.builder()
                .id("member-123")
                .firstName("John")
                .lastName("Doe")
                .email("john@example.com")
                .phone("+919876543210")
                .dateOfBirth(LocalDate.of(1990, 1, 15))
                .gender(Member.Gender.MALE)
                .relationship(Member.RelationshipType.SELF)
                .build();

        samplePolicy = Policy.builder()
                .id("policy-123")
                .policyNumber("POL-123456")
                .planType(Policy.PlanType.GOLD)
                .status(Policy.PolicyStatus.PENDING_PAYMENT)
                .primaryHolder(primaryMember)
                .effectiveDate(LocalDate.now())
                .expiryDate(LocalDate.now().plusYears(1))
                .premium(new BigDecimal("500.00"))
                .currency("USD")
                .coverageLimits(CoverageLimits.builder()
                        .annualMax(new BigDecimal("250000"))
                        .lifetimeMax(new BigDecimal("2500000"))
                        .deductible(new BigDecimal("1000"))
                        .copayPercentage(20)
                        .hospitalizationLimit(new BigDecimal("150000"))
                        .outpatientLimit(new BigDecimal("25000"))
                        .pharmacyLimit(new BigDecimal("10000"))
                        .dentalLimit(new BigDecimal("5000"))
                        .visionLimit(new BigDecimal("2000"))
                        .build())
                .build();
    }

    @Nested
    @DisplayName("Policy Creation Tests")
    class PolicyCreationTests {

        @Test
        @DisplayName("Should create policy with correct premium for BRONZE plan")
        void shouldCreatePolicyWithBronzePremium() {
            // Given
            when(policyRepository.save(any(Policy.class))).thenAnswer(i -> {
                Policy p = i.getArgument(0);
                p.setId("new-policy-id");
                p.setPolicyNumber("POL-" + System.currentTimeMillis());
                return p;
            });

            PolicyDTO.CreateRequest request = PolicyDTO.CreateRequest.builder()
                    .planType(Policy.PlanType.BRONZE)
                    .primaryHolder(MemberDTO.builder()
                            .firstName("Jane")
                            .lastName("Smith")
                            .email("jane@example.com")
                            .phone("+919876543210")
                            .dateOfBirth(LocalDate.of(1995, 5, 20))
                            .gender(Member.Gender.FEMALE)
                            .build())
                    .effectiveDate(LocalDate.now().plusDays(1))
                    .build();

            // When
            PolicyDTO.Response response = policyService.createPolicy(request);

            // Then
            assertThat(response).isNotNull();
            assertThat(response.getPlanType()).isEqualTo(Policy.PlanType.BRONZE);
            assertThat(response.getStatus()).isEqualTo(Policy.PolicyStatus.PENDING_PAYMENT);
            assertThat(response.getPremium()).isEqualByComparingTo(new BigDecimal("150.00")); // BRONZE = $150
            verify(policyRepository).save(any(Policy.class));
        }

        @Test
        @DisplayName("Should create policy with correct premium for PLATINUM plan")
        void shouldCreatePolicyWithPlatinumPremium() {
            // Given
            when(policyRepository.save(any(Policy.class))).thenAnswer(i -> {
                Policy p = i.getArgument(0);
                p.setId("new-policy-id");
                return p;
            });

            PolicyDTO.CreateRequest request = PolicyDTO.CreateRequest.builder()
                    .planType(Policy.PlanType.PLATINUM)
                    .primaryHolder(MemberDTO.builder()
                            .firstName("Premium")
                            .lastName("User")
                            .email("premium@example.com")
                            .phone("+919876543210")
                            .dateOfBirth(LocalDate.of(1985, 3, 10))
                            .gender(Member.Gender.MALE)
                            .build())
                    .effectiveDate(LocalDate.now().plusDays(1))
                    .build();

            // When
            PolicyDTO.Response response = policyService.createPolicy(request);

            // Then
            assertThat(response.getPlanType()).isEqualTo(Policy.PlanType.PLATINUM);
            assertThat(response.getPremium()).isEqualByComparingTo(new BigDecimal("800.00")); // PLATINUM = $800
        }

        @Test
        @DisplayName("Should set correct coverage limits for GOLD plan")
        void shouldSetCorrectCoverageLimitsForGoldPlan() {
            // Given
            when(policyRepository.save(any(Policy.class))).thenAnswer(i -> i.getArgument(0));

            PolicyDTO.CreateRequest request = PolicyDTO.CreateRequest.builder()
                    .planType(Policy.PlanType.GOLD)
                    .primaryHolder(MemberDTO.builder()
                            .firstName("Gold")
                            .lastName("Member")
                            .email("gold@example.com")
                            .phone("+919876543210")
                            .dateOfBirth(LocalDate.of(1992, 7, 25))
                            .gender(Member.Gender.FEMALE)
                            .build())
                    .effectiveDate(LocalDate.now().plusDays(1))
                    .build();

            // When
            PolicyDTO.Response response = policyService.createPolicy(request);

            // Then
            assertThat(response.getCoverageLimits()).isNotNull();
            assertThat(response.getCoverageLimits().getCopayPercentage()).isEqualTo(20); // GOLD = 20%
            assertThat(response.getCoverageLimits().getDeductible()).isEqualByComparingTo(new BigDecimal("1000")); // GOLD
                                                                                                                   // =
                                                                                                                   // $1000
        }

        @Test
        @DisplayName("Should set expiry date to 1 year from effective date")
        void shouldSetExpiryDateCorrectly() {
            // Given
            LocalDate effectiveDate = LocalDate.of(2026, 3, 15);
            when(policyRepository.save(any(Policy.class))).thenAnswer(i -> i.getArgument(0));

            PolicyDTO.CreateRequest request = PolicyDTO.CreateRequest.builder()
                    .planType(Policy.PlanType.SILVER)
                    .primaryHolder(MemberDTO.builder()
                            .firstName("Test")
                            .lastName("User")
                            .email("test@example.com")
                            .phone("+919876543210")
                            .dateOfBirth(LocalDate.of(1990, 1, 1))
                            .gender(Member.Gender.MALE)
                            .build())
                    .effectiveDate(effectiveDate)
                    .build();

            // When
            PolicyDTO.Response response = policyService.createPolicy(request);

            // Then
            assertThat(response.getEffectiveDate()).isEqualTo(effectiveDate);
            assertThat(response.getExpiryDate()).isEqualTo(effectiveDate.plusYears(1));
        }
    }

    @Nested
    @DisplayName("Get Policy Tests")
    class GetPolicyTests {

        @Test
        @DisplayName("Should return policy by ID")
        void shouldReturnPolicyById() {
            // Given
            when(policyRepository.findById("policy-123")).thenReturn(Optional.of(samplePolicy));

            // When
            PolicyDTO.Response response = policyService.getPolicy("policy-123");

            // Then
            assertThat(response).isNotNull();
            assertThat(response.getId()).isEqualTo("policy-123");
            assertThat(response.getPolicyNumber()).isEqualTo("POL-123456");
            assertThat(response.getPlanType()).isEqualTo(Policy.PlanType.GOLD);
        }

        @Test
        @DisplayName("Should throw exception for non-existent policy")
        void shouldThrowExceptionForNonExistentPolicy() {
            // Given
            when(policyRepository.findById("non-existent")).thenReturn(Optional.empty());

            // When/Then
            assertThatThrownBy(() -> policyService.getPolicy("non-existent"))
                    .isInstanceOf(RuntimeException.class);
        }
    }

    @Nested
    @DisplayName("List Policies Tests")
    class ListPoliciesTests {

        @Test
        @DisplayName("Should return paginated list of policies")
        void shouldReturnPaginatedPolicies() {
            // Given
            Page<Policy> policyPage = new PageImpl<>(List.of(samplePolicy));
            when(policyRepository.findAll(any(Pageable.class))).thenReturn(policyPage);

            // When
            var response = policyService.listPolicies(null, null, 0, 10);

            // Then
            assertThat(response.getContent()).hasSize(1);
            assertThat(response.getTotalElements()).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("Cancel Policy Tests")
    class CancelPolicyTests {

        @Test
        @DisplayName("Should cancel active policy")
        void shouldCancelActivePolicy() {
            // Given
            samplePolicy.setStatus(Policy.PolicyStatus.ACTIVE);
            when(policyRepository.findById("policy-123")).thenReturn(Optional.of(samplePolicy));
            when(policyRepository.save(any(Policy.class))).thenAnswer(i -> i.getArgument(0));

            // When
            policyService.cancelPolicy("policy-123", "Customer requested cancellation");

            // Then
            assertThat(samplePolicy.getStatus()).isEqualTo(Policy.PolicyStatus.CANCELLED);
            verify(policyRepository).save(samplePolicy);
        }
    }

    @Nested
    @DisplayName("Add Dependent Tests")
    class AddDependentTests {

        @Test
        @DisplayName("Should add dependent to policy and recalculate premium")
        void shouldAddDependentAndRecalculatePremium() {
            // Given
            samplePolicy.setStatus(Policy.PolicyStatus.ACTIVE);
            when(policyRepository.findById("policy-123")).thenReturn(Optional.of(samplePolicy));
            when(policyRepository.save(any(Policy.class))).thenAnswer(i -> i.getArgument(0));

            MemberDTO dependent = MemberDTO.builder()
                    .firstName("Child")
                    .lastName("Doe")
                    .email("child@example.com")
                    .dateOfBirth(LocalDate.of(2020, 6, 15))
                    .gender(Member.Gender.MALE)
                    .relationship(Member.RelationshipType.CHILD)
                    .build();

            // When
            PolicyDTO.Response response = policyService.addDependent("policy-123", dependent);

            // Then
            assertThat(response).isNotNull();
            // Premium should increase by 50% for dependent (based on actual implementation)
            // Original GOLD = $500, with 1 dependent = $500 + ($500 * 0.50) = $750
            assertThat(response.getPremium()).isGreaterThan(new BigDecimal("500.00"));
            verify(policyRepository).save(samplePolicy);
        }
    }

    @Nested
    @DisplayName("Premium Calculation Tests")
    class PremiumCalculationTests {

        @Test
        @DisplayName("Premium for BRONZE plan should be $150")
        void bronzePremiumShouldBe150() {
            // Given
            when(policyRepository.save(any(Policy.class))).thenAnswer(i -> i.getArgument(0));

            // When
            PolicyDTO.CreateRequest request = PolicyDTO.CreateRequest.builder()
                    .planType(Policy.PlanType.BRONZE)
                    .primaryHolder(MemberDTO.builder()
                            .firstName("Test")
                            .lastName("User")
                            .email("test@example.com")
                            .phone("+919876543210")
                            .dateOfBirth(LocalDate.of(1990, 1, 1))
                            .gender(Member.Gender.MALE)
                            .build())
                    .effectiveDate(LocalDate.now().plusDays(1))
                    .build();
            PolicyDTO.Response response = policyService.createPolicy(request);

            // Then
            assertThat(response.getPremium()).isEqualByComparingTo(new BigDecimal("150.00"));
        }

        @Test
        @DisplayName("Premium for SILVER plan should be $300")
        void silverPremiumShouldBe300() {
            // Given
            when(policyRepository.save(any(Policy.class))).thenAnswer(i -> i.getArgument(0));

            // When
            PolicyDTO.CreateRequest request = PolicyDTO.CreateRequest.builder()
                    .planType(Policy.PlanType.SILVER)
                    .primaryHolder(MemberDTO.builder()
                            .firstName("Test")
                            .lastName("User")
                            .email("test@example.com")
                            .phone("+919876543210")
                            .dateOfBirth(LocalDate.of(1990, 1, 1))
                            .gender(Member.Gender.MALE)
                            .build())
                    .effectiveDate(LocalDate.now().plusDays(1))
                    .build();
            PolicyDTO.Response response = policyService.createPolicy(request);

            // Then
            assertThat(response.getPremium()).isEqualByComparingTo(new BigDecimal("300.00"));
        }

        @Test
        @DisplayName("Premium for GOLD plan should be $500")
        void goldPremiumShouldBe500() {
            // Given
            when(policyRepository.save(any(Policy.class))).thenAnswer(i -> i.getArgument(0));

            // When
            PolicyDTO.CreateRequest request = PolicyDTO.CreateRequest.builder()
                    .planType(Policy.PlanType.GOLD)
                    .primaryHolder(MemberDTO.builder()
                            .firstName("Test")
                            .lastName("User")
                            .email("test@example.com")
                            .phone("+919876543210")
                            .dateOfBirth(LocalDate.of(1990, 1, 1))
                            .gender(Member.Gender.MALE)
                            .build())
                    .effectiveDate(LocalDate.now().plusDays(1))
                    .build();
            PolicyDTO.Response response = policyService.createPolicy(request);

            // Then
            assertThat(response.getPremium()).isEqualByComparingTo(new BigDecimal("500.00"));
        }

        @Test
        @DisplayName("Premium for PLATINUM plan should be $800")
        void platinumPremiumShouldBe800() {
            // Given
            when(policyRepository.save(any(Policy.class))).thenAnswer(i -> i.getArgument(0));

            // When
            PolicyDTO.CreateRequest request = PolicyDTO.CreateRequest.builder()
                    .planType(Policy.PlanType.PLATINUM)
                    .primaryHolder(MemberDTO.builder()
                            .firstName("Test")
                            .lastName("User")
                            .email("test@example.com")
                            .phone("+919876543210")
                            .dateOfBirth(LocalDate.of(1990, 1, 1))
                            .gender(Member.Gender.MALE)
                            .build())
                    .effectiveDate(LocalDate.now().plusDays(1))
                    .build();
            PolicyDTO.Response response = policyService.createPolicy(request);

            // Then
            assertThat(response.getPremium()).isEqualByComparingTo(new BigDecimal("800.00"));
        }

        @Test
        @DisplayName("Premium should increase by 50% per dependent")
        void premiumShouldIncreaseWithDependents() {
            // Given
            when(policyRepository.save(any(Policy.class))).thenAnswer(i -> i.getArgument(0));

            MemberDTO dependent = MemberDTO.builder()
                    .firstName("Child")
                    .lastName("Test")
                    .email("child@example.com")
                    .dateOfBirth(LocalDate.of(2020, 1, 1))
                    .gender(Member.Gender.MALE)
                    .relationship(Member.RelationshipType.CHILD)
                    .build();

            // When - GOLD with 1 dependent
            PolicyDTO.CreateRequest request = PolicyDTO.CreateRequest.builder()
                    .planType(Policy.PlanType.GOLD)
                    .primaryHolder(MemberDTO.builder()
                            .firstName("Test")
                            .lastName("User")
                            .email("test@example.com")
                            .phone("+919876543210")
                            .dateOfBirth(LocalDate.of(1990, 1, 1))
                            .gender(Member.Gender.MALE)
                            .build())
                    .dependents(List.of(dependent))
                    .effectiveDate(LocalDate.now().plusDays(1))
                    .build();
            PolicyDTO.Response response = policyService.createPolicy(request);

            // Then - 1 dependent: $500 + (0.50 * $500) = $750
            assertThat(response.getPremium()).isEqualByComparingTo(new BigDecimal("750.00"));
        }
    }
}

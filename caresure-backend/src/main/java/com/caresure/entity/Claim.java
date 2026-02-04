package com.caresure.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "claims")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Claim {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(unique = true, nullable = false)
    private String claimNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "policy_id", nullable = false)
    private Policy policy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "provider_id", nullable = false)
    private Provider provider;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ClaimStatus status;

    @Column(nullable = false)
    private LocalDate serviceDate;

    private LocalDateTime submissionDate;

    @OneToMany(mappedBy = "claim", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<ClaimLine> lineItems = new ArrayList<>();

    @Column(precision = 10, scale = 2)
    private BigDecimal totalBilled;

    @Column(precision = 10, scale = 2)
    private BigDecimal totalApproved;

    @Column(precision = 10, scale = 2)
    private BigDecimal patientResponsibility;

    @Enumerated(EnumType.STRING)
    private DenialReason denialReason;

    private String denialNotes;

    private LocalDateTime processedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        submissionDate = LocalDateTime.now();
        if (claimNumber == null) {
            claimNumber = "CLM-" + System.currentTimeMillis();
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public void addLineItem(ClaimLine line) {
        lineItems.add(line);
        line.setClaim(this);
    }

    public enum ClaimStatus {
        SUBMITTED, UNDER_REVIEW, PENDING_INFO, APPROVED, PARTIALLY_APPROVED, DENIED, PAID, APPEALED
    }

    public enum DenialReason {
        NOT_COVERED, PRE_EXISTING, LIMIT_EXCEEDED, WAITING_PERIOD, OUT_OF_NETWORK, NO_PRIOR_AUTH, POLICY_INACTIVE,
        DUPLICATE
    }
}

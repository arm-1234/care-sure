package com.caresure.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "policies")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Policy {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(unique = true, nullable = false)
    private String policyNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PlanType planType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PolicyStatus status;

    @OneToOne(cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @JoinColumn(name = "primary_holder_id")
    private Member primaryHolder;

    @OneToMany(mappedBy = "policy", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<Member> dependents = new ArrayList<>();

    @Column(nullable = false)
    private LocalDate effectiveDate;

    @Column(nullable = false)
    private LocalDate expiryDate;

    @Column(precision = 10, scale = 2)
    private BigDecimal premium;

    private String currency;

    @Embedded
    private CoverageLimits coverageLimits;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (policyNumber == null) {
            policyNumber = "POL-" + System.currentTimeMillis();
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public void addDependent(Member dependent) {
        dependents.add(dependent);
        dependent.setPolicy(this);
    }

    public void removeDependent(Member dependent) {
        dependents.remove(dependent);
        dependent.setPolicy(null);
    }

    public enum PlanType {
        BRONZE, SILVER, GOLD, PLATINUM
    }

    public enum PolicyStatus {
        DRAFT, PENDING_PAYMENT, ACTIVE, LAPSED, CANCELLED, EXPIRED
    }
}

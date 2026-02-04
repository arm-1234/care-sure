package com.caresure.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

@Entity
@Table(name = "claim_lines")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClaimLine {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "claim_id", nullable = false)
    private Claim claim;

    @Column(nullable = false)
    private String procedureCode;

    private String diagnosisCode;

    private String description;

    private Integer quantity;

    @Column(precision = 10, scale = 2)
    private BigDecimal billedAmount;

    @Column(precision = 10, scale = 2)
    private BigDecimal approvedAmount;

    private String adjudicationNotes;
}

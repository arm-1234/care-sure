package com.caresure.entity;

import jakarta.persistence.Embeddable;
import lombok.*;
import java.math.BigDecimal;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CoverageLimits {

    private BigDecimal annualMax;
    private BigDecimal lifetimeMax;
    private BigDecimal deductible;
    private Integer copayPercentage;
    private BigDecimal hospitalizationLimit;
    private BigDecimal outpatientLimit;
    private BigDecimal pharmacyLimit;
    private BigDecimal dentalLimit;
    private BigDecimal visionLimit;
}

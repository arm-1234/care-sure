package com.caresure.dto;

import lombok.*;
import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CoverageLimitsDTO {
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

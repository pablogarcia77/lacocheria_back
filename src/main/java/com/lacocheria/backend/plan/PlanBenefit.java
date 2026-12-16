package com.lacocheria.backend.plan;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.math.BigDecimal;

@Embeddable
public class PlanBenefit {
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BenefitType type;

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(precision = 5, scale = 2)
    private BigDecimal discountPercent;

    protected PlanBenefit() {}

    public PlanBenefit(BenefitType type, String description, BigDecimal discountPercent) {
        this.type = type;
        this.description = description;
        this.discountPercent = discountPercent;
    }

    public BenefitType getType() { return type; }
    public String getDescription() { return description; }
    public BigDecimal getDiscountPercent() { return discountPercent; }
}

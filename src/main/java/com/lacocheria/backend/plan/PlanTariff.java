package com.lacocheria.backend.plan;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "plan_tariffs", uniqueConstraints = @UniqueConstraint(columnNames = {"plan_id", "effective_from"}))
public class PlanTariff {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_id", nullable = false)
    private Plan plan;

    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal monthlyFee;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal adherentFee;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    protected PlanTariff() {}

    PlanTariff(Plan plan, LocalDate effectiveFrom, BigDecimal monthlyFee, BigDecimal adherentFee) {
        this.plan = plan;
        this.effectiveFrom = effectiveFrom;
        this.monthlyFee = monthlyFee;
        this.adherentFee = adherentFee;
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public LocalDate getEffectiveFrom() { return effectiveFrom; }
    public BigDecimal getMonthlyFee() { return monthlyFee; }
    public BigDecimal getAdherentFee() { return adherentFee; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}

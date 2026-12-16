package com.lacocheria.backend.billing;

import com.lacocheria.backend.plan.PlanTariff;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
public class InstallmentAmountChange {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "installment_id", nullable = false, updatable = false)
    private Installment installment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tariff_id", nullable = false, updatable = false)
    private PlanTariff tariff;

    @Column(nullable = false, precision = 15, scale = 2, updatable = false)
    private BigDecimal oldAmount;

    @Column(nullable = false, precision = 15, scale = 2, updatable = false)
    private BigDecimal newAmount;

    @Column(nullable = false, updatable = false)
    private LocalDateTime changedAt;

    protected InstallmentAmountChange() {}

    InstallmentAmountChange(Installment installment, PlanTariff tariff, BigDecimal oldAmount,
                            BigDecimal newAmount) {
        this.installment = installment;
        this.tariff = tariff;
        this.oldAmount = oldAmount;
        this.newAmount = newAmount;
        this.changedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getTariffId() { return tariff.getId(); }
    public BigDecimal getOldAmount() { return oldAmount; }
    public BigDecimal getNewAmount() { return newAmount; }
    public LocalDateTime getChangedAt() { return changedAt; }
}

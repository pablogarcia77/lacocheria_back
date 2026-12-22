package com.lacocheria.backend.billing;

import com.lacocheria.backend.plan.PlanTariff;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OrderBy;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "installments", uniqueConstraints = @UniqueConstraint(columnNames = {"family_id", "period"}))
public class Installment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "family_id", nullable = false)
    private Long familyId;

    // The first day represents a YearMonth in SQL, retaining a portable unique constraint.
    @Column(nullable = false)
    private LocalDate period;

    @Column(nullable = false)
    private LocalDate dueDate;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @OneToMany(mappedBy = "installment", cascade = CascadeType.ALL)
    private List<InstallmentPayment> payments = new ArrayList<>();

    @OneToMany(mappedBy = "installment", cascade = CascadeType.ALL)
    @OrderBy("changedAt ASC, id ASC")
    private List<InstallmentAmountChange> amountChanges = new ArrayList<>();

    protected Installment() {}

    public Installment(Long familyId, YearMonth period, BigDecimal amount) {
        this.familyId = familyId;
        this.period = period.atDay(1);
        this.dueDate = period.atEndOfMonth();
        this.amount = amount;
    }

    public void addPayment(BigDecimal amount, LocalDate paymentDate, String reference,
                           PaymentMethod method) {
        payments.add(new InstallmentPayment(this, amount, paymentDate, reference, method));
    }

    void reprice(BigDecimal newAmount, PlanTariff tariff) {
        if (amount.compareTo(newAmount) != 0) {
            amountChanges.add(new InstallmentAmountChange(this, tariff, amount, newAmount));
            amount = newAmount;
        }
    }

    public BigDecimal getPaidAmount() {
        return payments.stream().map(InstallmentPayment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public InstallmentStatus getStatus() {
        BigDecimal paid = getPaidAmount();
        if (paid.compareTo(amount) >= 0) return InstallmentStatus.PAGADA;
        return paid.signum() == 0 ? InstallmentStatus.PENDIENTE : InstallmentStatus.PARCIAL;
    }

    public Long getId() { return id; }
    public Long getFamilyId() { return familyId; }
    public YearMonth getPeriod() { return YearMonth.from(period); }
    public LocalDate getDueDate() { return dueDate; }
    public BigDecimal getAmount() { return amount; }
    public List<InstallmentPayment> getPayments() { return List.copyOf(payments); }
    public List<InstallmentAmountChange> getAmountChanges() { return List.copyOf(amountChanges); }
}

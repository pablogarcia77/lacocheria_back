package com.lacocheria.backend.billing;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
public class InstallmentPayment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "installment_id", nullable = false)
    private Installment installment;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private LocalDate paymentDate;

    @Column(nullable = false)
    private String reference;

    @Enumerated(EnumType.STRING)
    @Column
    private PaymentMethod method;

    protected InstallmentPayment() {}

    InstallmentPayment(Installment installment, BigDecimal amount, LocalDate paymentDate,
                       String reference, PaymentMethod method) {
        this.installment = installment;
        this.amount = amount;
        this.paymentDate = paymentDate;
        this.reference = reference;
        this.method = method;
    }

    public Long getId() { return id; }
    public BigDecimal getAmount() { return amount; }
    public LocalDate getPaymentDate() { return paymentDate; }
    public String getReference() { return reference; }
    public PaymentMethod getMethod() { return method; }
}

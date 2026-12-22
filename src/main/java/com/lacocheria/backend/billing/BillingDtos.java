package com.lacocheria.backend.billing;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

public final class BillingDtos {
    private BillingDtos() {}

    public record CreateInstallmentRequest(@NotNull @Positive Long familyId,
                                           @NotNull YearMonth period) {}

    public record PaymentRequest(
            @NotNull @DecimalMin(value = "0.00", inclusive = false)
            @Digits(integer = 13, fraction = 2) BigDecimal amount,
            @NotNull LocalDate paymentDate,
            @NotBlank String reference,
            PaymentMethod method) {}

    public record PaymentView(Long id, BigDecimal amount, LocalDate paymentDate,
                              String reference, PaymentMethod method) {
        static PaymentView from(InstallmentPayment payment) {
            return new PaymentView(payment.getId(), payment.getAmount(),
                    payment.getPaymentDate(), payment.getReference(), payment.getMethod());
        }
    }

    public record AmountChangeView(Long id, BigDecimal oldAmount, BigDecimal newAmount,
                                   LocalDateTime changedAt, Long tariffId) {
        static AmountChangeView from(InstallmentAmountChange change) {
            return new AmountChangeView(change.getId(), change.getOldAmount(), change.getNewAmount(),
                    change.getChangedAt(), change.getTariffId());
        }
    }

    public record InstallmentView(Long id, Long familyId, YearMonth period, LocalDate dueDate,
                                  BigDecimal amount, BigDecimal paidAmount,
                                  InstallmentStatus status, List<PaymentView> payments,
                                  List<AmountChangeView> amountChanges) {
        static InstallmentView from(Installment installment) {
            return new InstallmentView(installment.getId(), installment.getFamilyId(),
                    installment.getPeriod(), installment.getDueDate(), installment.getAmount(),
                    installment.getPaidAmount(), installment.getStatus(),
                    installment.getPayments().stream().map(PaymentView::from).toList(),
                    installment.getAmountChanges().stream().map(AmountChangeView::from).toList());
        }
    }
}

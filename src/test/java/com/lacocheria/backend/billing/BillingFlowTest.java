package com.lacocheria.backend.billing;

import com.lacocheria.backend.billing.BillingDtos.CreateInstallmentRequest;
import com.lacocheria.backend.billing.BillingDtos.PaymentRequest;
import com.lacocheria.backend.family.FamilyRelationship;
import com.lacocheria.backend.family.FamilyRequest;
import com.lacocheria.backend.family.FamilyService;
import com.lacocheria.backend.plan.FuneralService;
import com.lacocheria.backend.plan.PlanDtos.CreateRequest;
import com.lacocheria.backend.plan.PlanDtos.TariffRequest;
import com.lacocheria.backend.plan.PlanService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:billing-tests;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.jwt.secret=0123456789abcdef0123456789abcdef0123456789abcdef"
})
@Transactional
class BillingFlowTest {
    @Autowired PlanService plans;
    @Autowired FamilyService families;
    @Autowired BillingService billing;

    @Test
    void preservesBilledAmountAcrossTariffsAndEnforcesPaymentWindow() {
        Long planId = plans.create(new CreateRequest("Integral", 0, 99, FuneralService.CREMACION,
                "Cremación", List.of(), new TariffRequest(LocalDate.of(2026, 1, 1),
                new BigDecimal("10000"), new BigDecimal("2000")))).id();
        Long familyId = families.create(new FamilyRequest(planId, List.of(
                new FamilyRequest.MemberRequest("31000001", "Ana", "111", "Calle 1", FamilyRelationship.TITULAR, null),
                new FamilyRequest.MemberRequest("31000002", "Luis", "222", "Calle 2", FamilyRelationship.ADHERENTE, "Nieto")))).id();

        var june = billing.create(new CreateInstallmentRequest(familyId, YearMonth.of(2026, 6)));
        assertThat(june.amount()).isEqualByComparingTo("12000");
        assertThat(june.dueDate()).isEqualTo(LocalDate.of(2026, 6, 30));
        assertThatThrownBy(() -> plans.addTariff(planId, new TariffRequest(LocalDate.of(2026, 6, 1),
                new BigDecimal("11000"), new BigDecimal("2500"))))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode()).isEqualTo(HttpStatus.CONFLICT));

        plans.addTariff(planId, new TariffRequest(LocalDate.of(2026, 7, 1),
                new BigDecimal("13000"), new BigDecimal("3000")));
        var july = billing.create(new CreateInstallmentRequest(familyId, YearMonth.of(2026, 7)));
        assertThat(july.amount()).isEqualByComparingTo("16000");
        assertThat(billing.get(june.id()).amount()).isEqualByComparingTo("12000");
        assertThatThrownBy(() -> billing.create(new CreateInstallmentRequest(familyId, YearMonth.of(2026, 7))))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        assertThatThrownBy(() -> billing.pay(july.id(), new PaymentRequest(new BigDecimal("10"),
                LocalDate.of(2026, 8, 1), "Fuera")))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
        assertThat(billing.pay(july.id(), new PaymentRequest(new BigDecimal("6000"),
                LocalDate.of(2026, 7, 1), "Recibo 1")).status()).isEqualTo(InstallmentStatus.PARCIAL);
        assertThatThrownBy(() -> billing.pay(july.id(), new PaymentRequest(new BigDecimal("11000"),
                LocalDate.of(2026, 7, 31), "Exceso")))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        var paid = billing.pay(july.id(), new PaymentRequest(new BigDecimal("10000"),
                LocalDate.of(2026, 7, 31), "Recibo 2"));
        assertThat(paid.status()).isEqualTo(InstallmentStatus.PAGADA);
        assertThat(paid.paidAmount()).isEqualByComparingTo("16000");
    }
}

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
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:billing-tests;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.jwt.secret=0123456789abcdef0123456789abcdef0123456789abcdef"
})
class BillingFlowTest {
    @Autowired PlanService plans;
    @Autowired FamilyService families;
    @Autowired BillingService billing;
    @Autowired JsonMapper json;

    @Test
    void preservesEarlierMonthsAndAcceptsLatePayments() {
        Long planId = plans.create(new CreateRequest("Integral", 0, 99,
                "Parcela o cremación", List.of(), new TariffRequest(LocalDate.of(2026, 1, 1),
                new BigDecimal("10000"), new BigDecimal("2000")))).id();
        Long familyId = families.create(new FamilyRequest(planId, FuneralService.CREMACION, List.of(
                new FamilyRequest.MemberRequest("31000001", "Ana", "111", "Calle 1", LocalDate.of(1980, 1, 1), FamilyRelationship.TITULAR, null),
                new FamilyRequest.MemberRequest("31000002", "Luis", "222", "Calle 2", LocalDate.of(2000, 1, 1), FamilyRelationship.ADHERENTE, "Nieto")))).id();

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
                LocalDate.of(2026, 6, 30), "Antes", null)))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
        assertThat(billing.pay(july.id(), new PaymentRequest(new BigDecimal("6000"),
                LocalDate.of(2026, 8, 1), "Recibo 1", null)).status()).isEqualTo(InstallmentStatus.PARCIAL);
        assertThatThrownBy(() -> billing.pay(july.id(), new PaymentRequest(new BigDecimal("11000"),
                LocalDate.of(2026, 7, 31), "Exceso", null)))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        var paid = billing.pay(july.id(), new PaymentRequest(new BigDecimal("10000"),
                LocalDate.of(2027, 2, 1), "Recibo 2", null));
        assertThat(paid.status()).isEqualTo(InstallmentStatus.PAGADA);
        assertThat(paid.paidAmount()).isEqualByComparingTo("16000");
    }

    @Test
    void persistsPaymentMethodsAndAcceptsRequestsWithoutMethod() throws Exception {
        Long planId = createPlan("Medios de pago", "100", "0");
        Long familyId = createFamily(planId, "36000001");
        var installment = billing.create(new CreateInstallmentRequest(familyId, YearMonth.of(2026, 7)));

        for (PaymentMethod method : PaymentMethod.values()) {
            String body = """
                    {"amount":20,"paymentDate":"2026-07-10","reference":"Recibo %s","method":"%s"}
                    """.formatted(method, method);
            PaymentRequest request = json.readValue(body, PaymentRequest.class);
            assertThat(request.method()).isEqualTo(method);
            billing.pay(installment.id(), request);
        }
        PaymentRequest oldRequest = json.readValue(
                """
                {"amount":20,"paymentDate":"2026-07-10","reference":"Recibo anterior"}
                """, PaymentRequest.class);
        assertThat(oldRequest.method()).isNull();
        billing.pay(installment.id(), oldRequest);

        var saved = billing.get(installment.id());
        assertThat(saved.payments()).extracting(BillingDtos.PaymentView::method)
                .containsExactlyInAnyOrder(PaymentMethod.EFECTIVO, PaymentMethod.TRANSFERENCIA,
                        PaymentMethod.DEBITO, PaymentMethod.CREDITO, null);
        var response = json.readTree(json.writeValueAsString(saved));
        List<String> responseMethods = new ArrayList<>();
        for (var payment : response.path("payments")) {
            assertThat(payment.path("reference").asText()).isNotBlank();
            responseMethods.add(payment.path("method").isNull() ? null : payment.path("method").asText());
            if (payment.path("reference").asText().equals("Recibo anterior")) {
                assertThat(payment.path("method").isNull()).isTrue();
            }
        }
        assertThat(responseMethods).containsExactlyInAnyOrder(
                "EFECTIVO", "TRANSFERENCIA", "DEBITO", "CREDITO", null);
    }

    @Test
    void tariffMustStartOnFirstDayForBothNewAndExistingPlans() {
        assertThatThrownBy(() -> plans.create(new CreateRequest("Fecha inválida", 0, 99,
                "Parcela o cremación", List.of(),
                new TariffRequest(LocalDate.of(2026, 1, 2), new BigDecimal("100"), BigDecimal.ZERO))))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));

        Long planId = createPlan("Fecha inicial", "100", "10");
        assertThatThrownBy(() -> plans.addTariff(planId,
                new TariffRequest(LocalDate.of(2026, 7, 31), new BigDecimal("150"), BigDecimal.ZERO)))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
        assertThat(plans.history(planId)).hasSize(1);
    }

    @Test
    void repricesPendingAndPartialInstallmentsAcrossFamiliesButNeverPaidOnes() {
        Long planId = createPlan("Multifamiliar", "100", "10");
        Long firstFamily = createFamily(planId, "32000001", "32000002");
        Long secondFamily = createFamily(planId, "32000003");
        var oldMonth = billing.create(new CreateInstallmentRequest(firstFamily, YearMonth.of(2026, 6)));
        var pending = billing.create(new CreateInstallmentRequest(firstFamily, YearMonth.of(2026, 7)));
        var paid = billing.create(new CreateInstallmentRequest(secondFamily, YearMonth.of(2026, 7)));
        var partial = billing.create(new CreateInstallmentRequest(secondFamily, YearMonth.of(2026, 8)));
        billing.pay(paid.id(), new PaymentRequest(new BigDecimal("100"), LocalDate.of(2026, 7, 2), "Completo", null));
        billing.pay(partial.id(), new PaymentRequest(new BigDecimal("40"), LocalDate.of(2026, 9, 5), "Parcial", null));

        var tariff = plans.addTariff(planId,
                new TariffRequest(LocalDate.of(2026, 7, 1), new BigDecimal("150"), new BigDecimal("20")));
        assertThat(billing.get(oldMonth.id()).amount()).isEqualByComparingTo("110");
        assertThat(billing.get(oldMonth.id()).amountChanges()).isEmpty();
        var updatedPending = billing.get(pending.id());
        assertThat(updatedPending.amount()).isEqualByComparingTo("170");
        assertThat(updatedPending.status()).isEqualTo(InstallmentStatus.PENDIENTE);
        assertThat(updatedPending.amountChanges()).singleElement().satisfies(change -> {
            assertThat(change.oldAmount()).isEqualByComparingTo("110");
            assertThat(change.newAmount()).isEqualByComparingTo("170");
            assertThat(change.changedAt()).isNotNull();
            assertThat(change.tariffId()).isEqualTo(tariff.id());
        });
        var updatedPartial = billing.get(partial.id());
        assertThat(updatedPartial.amount()).isEqualByComparingTo("150");
        assertThat(updatedPartial.paidAmount()).isEqualByComparingTo("40");
        assertThat(updatedPartial.status()).isEqualTo(InstallmentStatus.PARCIAL);
        assertThat(updatedPartial.amountChanges()).singleElement().satisfies(change -> {
            assertThat(change.oldAmount()).isEqualByComparingTo("100");
            assertThat(change.newAmount()).isEqualByComparingTo("150");
            assertThat(change.tariffId()).isEqualTo(tariff.id());
        });
        assertThat(billing.get(paid.id()).amount()).isEqualByComparingTo("100");
        assertThat(billing.get(paid.id()).amountChanges()).isEmpty();
        assertThat(billing.get(paid.id()).status()).isEqualTo(InstallmentStatus.PAGADA);
        assertThat(billing.listForFamily(secondFamily)).extracting(view -> view.amountChanges().size())
                .containsExactly(1, 0);
    }

    @Test
    void repricesEachMonthWithItsApplicableTariffAndCurrentAdherentCount() {
        Long planId = createPlan("Tarifas intermedias", "100", "10");
        var laterTariff = plans.addTariff(planId,
                new TariffRequest(LocalDate.of(2028, 1, 1), new BigDecimal("200"), new BigDecimal("20")));
        Long familyId = createFamily(planId, "34000001");
        var july = billing.create(new CreateInstallmentRequest(familyId, YearMonth.of(2026, 7)));
        var later = billing.create(new CreateInstallmentRequest(familyId, YearMonth.of(2028, 1)));
        families.update(familyId, new FamilyRequest(planId, FuneralService.CREMACION, List.of(
                new FamilyRequest.MemberRequest("34000001", "Titular", "111", "Calle 1",
                        LocalDate.of(1980, 1, 1), FamilyRelationship.TITULAR, null),
                new FamilyRequest.MemberRequest("34000002", "Adherente", "222", "Calle 2",
                        LocalDate.of(2000, 1, 1), FamilyRelationship.ADHERENTE, "Hijo"))));

        var posted = plans.addTariff(planId,
                new TariffRequest(LocalDate.of(2026, 7, 1), new BigDecimal("150"), new BigDecimal("15")));
        assertThat(billing.get(july.id()).amount()).isEqualByComparingTo("165");
        assertThat(billing.get(later.id()).amount()).isEqualByComparingTo("220");
        assertThat(billing.get(later.id()).amountChanges()).singleElement().satisfies(change -> {
            assertThat(change.oldAmount()).isEqualByComparingTo("200");
            assertThat(change.newAmount()).isEqualByComparingTo("220");
            assertThat(change.tariffId()).isEqualTo(posted.id());
        });
        assertThat(plans.history(planId)).extracting(tariff -> tariff.id())
                .contains(laterTariff.id(), posted.id());
    }

    @Test
    void lowerTariffKeepsPaidInstallmentsHistoricalAndPreservesExcessPaidOnOpenOnes() {
        Long planId = createPlan("Tarifa reducida", "100", "0");
        Long firstFamily = createFamily(planId, "33000001");
        Long secondFamily = createFamily(planId, "33000002");
        Long thirdFamily = createFamily(planId, "33000003");
        var pending = billing.create(new CreateInstallmentRequest(firstFamily, YearMonth.of(2026, 7)));
        var partial = billing.create(new CreateInstallmentRequest(secondFamily, YearMonth.of(2026, 7)));
        var paid = billing.create(new CreateInstallmentRequest(thirdFamily, YearMonth.of(2026, 7)));
        billing.pay(partial.id(), new PaymentRequest(new BigDecimal("90"), LocalDate.of(2026, 7, 10), "Parcial", null));
        billing.pay(paid.id(), new PaymentRequest(new BigDecimal("100"), LocalDate.of(2026, 7, 10), "Completo", null));

        var tariff = plans.addTariff(planId,
                new TariffRequest(LocalDate.of(2026, 7, 1), new BigDecimal("80"), BigDecimal.ZERO));
        assertThat(plans.history(planId)).hasSize(2);
        assertThat(billing.get(pending.id()).amount()).isEqualByComparingTo("80");
        var adjusted = billing.get(partial.id());
        assertThat(adjusted.amount()).isEqualByComparingTo("80");
        assertThat(adjusted.paidAmount()).isEqualByComparingTo("90");
        assertThat(adjusted.status()).isEqualTo(InstallmentStatus.PAGADA);
        assertThat(adjusted.payments()).singleElement().satisfies(payment ->
                assertThat(payment.reference()).isEqualTo("Parcial"));
        assertThat(adjusted.amountChanges()).singleElement().satisfies(change -> {
            assertThat(change.oldAmount()).isEqualByComparingTo("100");
            assertThat(change.newAmount()).isEqualByComparingTo("80");
            assertThat(change.tariffId()).isEqualTo(tariff.id());
        });
        assertThat(billing.get(paid.id()).amount()).isEqualByComparingTo("100");
        assertThat(billing.get(paid.id()).amountChanges()).isEmpty();
        assertThatThrownBy(() -> billing.pay(partial.id(), new PaymentRequest(
                new BigDecimal("1"), LocalDate.of(2026, 8, 1), "Extra", null)))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void tariffMaySetAmountEqualToPaymentsAlreadyReceived() {
        Long planId = createPlan("Saldo exacto", "100", "0");
        Long familyId = createFamily(planId, "35000001");
        var installment = billing.create(new CreateInstallmentRequest(familyId, YearMonth.of(2026, 7)));
        billing.pay(installment.id(), new PaymentRequest(new BigDecimal("90"),
                LocalDate.of(2026, 7, 31), "Recibo", null));

        var tariff = plans.addTariff(planId,
                new TariffRequest(LocalDate.of(2026, 7, 1), new BigDecimal("90"), BigDecimal.ZERO));
        var updated = billing.get(installment.id());
        assertThat(updated.amount()).isEqualByComparingTo("90");
        assertThat(updated.status()).isEqualTo(InstallmentStatus.PAGADA);
        assertThat(updated.amountChanges()).singleElement().satisfies(change -> {
            assertThat(change.oldAmount()).isEqualByComparingTo("100");
            assertThat(change.newAmount()).isEqualByComparingTo("90");
            assertThat(change.tariffId()).isEqualTo(tariff.id());
        });
    }

    private Long createPlan(String name, String fee, String adherentFee) {
        return plans.create(new CreateRequest(name, 0, 99, "Parcela o cremación",
                List.of(), new TariffRequest(LocalDate.of(2026, 1, 1),
                new BigDecimal(fee), new BigDecimal(adherentFee)))).id();
    }

    private Long createFamily(Long planId, String titularDni, String... adherentDnis) {
        List<FamilyRequest.MemberRequest> members = new ArrayList<>();
        members.add(new FamilyRequest.MemberRequest(titularDni, "Titular", "111", "Calle 1",
                LocalDate.of(1980, 1, 1), FamilyRelationship.TITULAR, null));
        for (String dni : adherentDnis) {
            members.add(new FamilyRequest.MemberRequest(dni, "Adherente", "222", "Calle 2",
                    LocalDate.of(2000, 1, 1), FamilyRelationship.ADHERENTE, "Hijo"));
        }
        return families.create(new FamilyRequest(planId, FuneralService.CREMACION, members)).id();
    }
}

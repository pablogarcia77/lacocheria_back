package com.lacocheria.backend.billing;

import com.lacocheria.backend.family.FamilyRepository;
import com.lacocheria.backend.plan.Plan;
import com.lacocheria.backend.plan.PlanTariff;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class BillingRepricingService {
    private final InstallmentRepository installments;
    private final FamilyRepository families;

    public BillingRepricingService(InstallmentRepository installments, FamilyRepository families) {
        this.installments = installments;
        this.families = families;
    }

    // Join the tariff transaction so an impossible partial balance rolls back the tariff and every audit row.
    @Transactional(propagation = Propagation.MANDATORY)
    public void reprice(Plan plan, PlanTariff newTariff) {
        List<Installment> affected = installments.findForTariffRepricing(
                plan.getId(), newTariff.getEffectiveFrom());
        Map<Long, Integer> adherents = new HashMap<>();
        List<AmountUpdate> updates = new ArrayList<>();
        // Each month uses its own effective tariff and today's family count; previously paid
        // installments are frozen. Validate every partial balance before changing any amount.
        for (Installment installment : affected) {
            BigDecimal paid = installment.getPaidAmount();
            if (paid.compareTo(installment.getAmount()) >= 0) continue;

            PlanTariff applicable = plan.tariffAt(installment.getPeriod().atDay(1));
            int count = adherents.computeIfAbsent(installment.getFamilyId(), familyId ->
                    families.findById(familyId).orElseThrow().getAdherentCount());
            BigDecimal amount = applicable.getMonthlyFee().add(
                    applicable.getAdherentFee().multiply(BigDecimal.valueOf(count)));
            if (amount.compareTo(paid) < 0) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "La nueva tarifa dejaría una cuota por debajo de sus pagos registrados");
            }
            if (amount.compareTo(installment.getAmount()) != 0) {
                updates.add(new AmountUpdate(installment, amount));
            }
        }
        for (AmountUpdate update : updates) {
            update.installment().reprice(update.amount(), newTariff);
        }
        installments.flush();
    }

    private record AmountUpdate(Installment installment, BigDecimal amount) {}
}

package com.lacocheria.backend.billing;

import com.lacocheria.backend.family.FamilyRepository;
import com.lacocheria.backend.plan.Plan;
import com.lacocheria.backend.plan.PlanTariff;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BillingRepricingService {
    private final InstallmentRepository installments;
    private final FamilyRepository families;

    public BillingRepricingService(InstallmentRepository installments, FamilyRepository families) {
        this.installments = installments;
        this.families = families;
    }

    // Tariff and every installment adjustment share one transaction.
    @Transactional(propagation = Propagation.MANDATORY)
    public void reprice(Plan plan, PlanTariff newTariff) {
        List<Installment> affected = installments.findForTariffRepricing(
                plan.getId(), newTariff.getEffectiveFrom());
        Map<Long, Integer> adherents = new HashMap<>();
        // A fully paid installment is historical. Open installments may be adjusted
        // below payments already collected; those payments remain untouched.
        for (Installment installment : affected) {
            BigDecimal paid = installment.getPaidAmount();
            if (paid.compareTo(installment.getAmount()) >= 0) continue;

            PlanTariff applicable = plan.tariffAt(installment.getPeriod().atDay(1));
            int count = adherents.computeIfAbsent(installment.getFamilyId(), familyId ->
                    families.findById(familyId).orElseThrow().getAdherentCount());
            BigDecimal amount = applicable.getMonthlyFee().add(
                    applicable.getAdherentFee().multiply(BigDecimal.valueOf(count)));
            if (amount.compareTo(installment.getAmount()) != 0) {
                installment.reprice(amount, newTariff);
            }
        }
        installments.flush();
    }

}

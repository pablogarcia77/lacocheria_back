package com.lacocheria.backend.billing;

import com.lacocheria.backend.billing.BillingDtos.CreateInstallmentRequest;
import com.lacocheria.backend.billing.BillingDtos.InstallmentView;
import com.lacocheria.backend.billing.BillingDtos.PaymentRequest;
import com.lacocheria.backend.family.Family;
import com.lacocheria.backend.family.FamilyRepository;
import com.lacocheria.backend.plan.Plan;
import com.lacocheria.backend.plan.PlanRepository;
import com.lacocheria.backend.plan.PlanTariff;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class BillingService {
    private final InstallmentRepository installments;
    private final FamilyRepository families;
    private final PlanRepository plans;

    public BillingService(InstallmentRepository installments, FamilyRepository families,
                          PlanRepository plans) {
        this.installments = installments;
        this.families = families;
        this.plans = plans;
    }

    @Transactional
    public InstallmentView create(CreateInstallmentRequest request) {
        Family family = families.findLockedById(request.familyId()).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Familia inexistente: " + request.familyId()));
        YearMonth period = request.period();
        LocalDate firstDay = period.atDay(1);
        if (installments.existsByFamilyIdAndPeriod(family.getId(), firstDay)) {
            throw duplicate(period);
        }
        Plan plan = plans.findById(family.getPlanId()).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                        "La familia no tiene un plan disponible"));
        PlanTariff tariff = plan.tariffAt(firstDay);
        BigDecimal amount = tariff.getMonthlyFee().add(
                tariff.getAdherentFee().multiply(BigDecimal.valueOf(family.getAdherentCount())));
        try {
            return InstallmentView.from(installments.saveAndFlush(
                    new Installment(family.getId(), period, amount)));
        } catch (DataIntegrityViolationException exception) {
            // The database constraint also protects simultaneous creations of the same month.
            throw duplicate(period);
        }
    }

    @Transactional(readOnly = true)
    public InstallmentView get(Long id) {
        return InstallmentView.from(installments.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Cuota inexistente: " + id)));
    }

    @Transactional(readOnly = true)
    public List<InstallmentView> listForFamily(Long familyId) {
        family(familyId);
        return installments.findByFamilyIdOrderByPeriodDesc(familyId).stream()
                .map(InstallmentView::from).toList();
    }

    @Transactional
    public InstallmentView pay(Long id, PaymentRequest request) {
        Installment installment = installments.findForPayment(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Cuota inexistente: " + id));
        YearMonth period = installment.getPeriod();
        if (request.paymentDate().isBefore(period.atDay(1))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El pago no puede ser anterior al primer día de " + period);
        }
        if (installment.getPaidAmount().add(request.amount()).compareTo(installment.getAmount()) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El pago excede el saldo pendiente de la cuota");
        }
        installment.addPayment(request.amount(), request.paymentDate(), request.reference(), request.method());
        installments.flush();
        return InstallmentView.from(installment);
    }

    private Family family(Long id) {
        return families.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Familia inexistente: " + id));
    }

    private static ResponseStatusException duplicate(YearMonth period) {
        return new ResponseStatusException(HttpStatus.CONFLICT,
                "Ya existe una cuota de esta familia para " + period);
    }
}

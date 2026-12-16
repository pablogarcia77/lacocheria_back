package com.lacocheria.backend.plan;

import com.lacocheria.backend.billing.BillingRepricingService;
import com.lacocheria.backend.plan.PlanDtos.BenefitView;
import com.lacocheria.backend.plan.PlanDtos.CreateRequest;
import com.lacocheria.backend.plan.PlanDtos.DetailsRequest;
import com.lacocheria.backend.plan.PlanDtos.PlanView;
import com.lacocheria.backend.plan.PlanDtos.TariffRequest;
import com.lacocheria.backend.plan.PlanDtos.TariffView;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PlanService {
    private final PlanRepository repository;
    private final BillingRepricingService repricing;

    public PlanService(PlanRepository repository, BillingRepricingService repricing) {
        this.repository = repository;
        this.repricing = repricing;
    }

    @Transactional
    public PlanView create(CreateRequest request) {
        validateAges(request.minAge(), request.maxAge());
        Plan plan = new Plan(request.name(), request.minAge(), request.maxAge(),
                request.funeralService(), request.funeralDetails(), benefits(request.details()));
        appendTariff(plan, request.tariff());
        return view(repository.saveAndFlush(plan));
    }

    @Transactional(readOnly = true)
    public List<PlanView> list() {
        return repository.findByActiveTrueOrderByNameAsc().stream().map(this::view).toList();
    }

    @Transactional(readOnly = true)
    public PlanView get(Long id) {
        return view(find(id));
    }

    @Transactional(readOnly = true)
    public List<TariffView> history(Long id) {
        return sortedTariffs(find(id));
    }

    @Transactional
    public PlanView update(Long id, DetailsRequest request) {
        Plan plan = active(id);
        validateAges(request.minAge(), request.maxAge());
        plan.update(request.name(), request.minAge(), request.maxAge(), request.funeralService(),
                request.funeralDetails(), benefits(request));
        return view(plan);
    }

    @Transactional
    public TariffView addTariff(Long id, TariffRequest request) {
        // Serialize tariff posts for this plan; the same transaction owns tariff, repricing and audit.
        Plan plan = repository.findForTariffUpdate(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Plan inexistente: " + id));
        if (!plan.isActive()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Plan archivado: " + id);
        }
        appendTariff(plan, request);
        repository.flush();
        PlanTariff tariff = plan.getTariffs().getLast();
        repricing.reprice(plan, tariff);
        return TariffView.from(tariff);
    }

    @Transactional
    public void archive(Long id) {
        active(id).archive();
    }

    private Plan find(Long id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Plan inexistente: " + id));
    }

    private Plan active(Long id) {
        Plan plan = find(id);
        if (!plan.isActive()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Plan archivado: " + id);
        }
        return plan;
    }

    private static void validateAges(int minAge, int maxAge) {
        if (minAge > maxAge) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La edad mínima no puede superar la máxima");
        }
    }

    private static List<PlanBenefit> benefits(DetailsRequest request) {
        return request.benefits().stream()
                .map(benefit -> new PlanBenefit(benefit.type(), benefit.description(), benefit.discountPercent()))
                .toList();
    }

    private static void appendTariff(Plan plan, TariffRequest request) {
        LocalDate proposed = request.effectiveFrom();
        if (proposed.getDayOfMonth() != 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La vigencia de la tarifa debe comenzar el primer día del mes");
        }
        for (PlanTariff existing : plan.getTariffs()) {
            LocalDate earlier = proposed.isBefore(existing.getEffectiveFrom())
                    ? proposed : existing.getEffectiveFrom();
            LocalDate later = proposed.isBefore(existing.getEffectiveFrom())
                    ? existing.getEffectiveFrom() : proposed;
            if (earlier.plusMonths(6).isAfter(later)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Las tarifas de un plan deben tener al menos seis meses entre vigencias");
            }
        }
        plan.addTariff(proposed, request.monthlyFee(), request.adherentFee());
    }

    private List<TariffView> sortedTariffs(Plan plan) {
        return plan.getTariffs().stream()
                .sorted(Comparator.comparing(PlanTariff::getEffectiveFrom))
                .map(TariffView::from).toList();
    }

    private PlanView view(Plan plan) {
        return new PlanView(plan.getId(), plan.getName(), plan.getMinAge(), plan.getMaxAge(),
                plan.getFuneralService(), plan.getFuneralDetails(),
                plan.getBenefits().stream().map(benefit -> new BenefitView(benefit.getType(),
                        benefit.getDescription(), benefit.getDiscountPercent())).toList(),
                sortedTariffs(plan), plan.isActive());
    }
}

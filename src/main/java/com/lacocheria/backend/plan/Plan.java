package com.lacocheria.backend.plan;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Entity
public class Plan {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private int minAge;

    @Column(nullable = false)
    private int maxAge;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FuneralService funeralService;

    @Column(nullable = false, length = 2000)
    private String funeralDetails;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "plan_benefits", joinColumns = @JoinColumn(name = "plan_id"))
    private List<PlanBenefit> benefits = new ArrayList<>();

    @OneToMany(mappedBy = "plan", cascade = CascadeType.ALL, orphanRemoval = false)
    private List<PlanTariff> tariffs = new ArrayList<>();

    @Column(nullable = false)
    private boolean active = true;

    protected Plan() {}

    public Plan(String name, int minAge, int maxAge, FuneralService funeralService,
                String funeralDetails, List<PlanBenefit> benefits) {
        update(name, minAge, maxAge, funeralService, funeralDetails, benefits);
    }

    public void update(String name, int minAge, int maxAge, FuneralService funeralService,
                       String funeralDetails, List<PlanBenefit> benefits) {
        this.name = name;
        this.minAge = minAge;
        this.maxAge = maxAge;
        this.funeralService = funeralService;
        this.funeralDetails = funeralDetails;
        this.benefits.clear();
        this.benefits.addAll(benefits);
    }

    public void addTariff(LocalDate effectiveFrom, BigDecimal monthlyFee, BigDecimal adherentFee) {
        PlanTariff tariff = new PlanTariff(this, effectiveFrom, monthlyFee, adherentFee);
        tariffs.add(tariff);
    }

    public PlanTariff tariffAt(LocalDate date) {
        return tariffs.stream()
                .filter(tariff -> !tariff.getEffectiveFrom().isAfter(date))
                .max(Comparator.comparing(PlanTariff::getEffectiveFrom))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                        "No hay tarifa vigente para el plan en " + date));
    }

    public BigDecimal getCurrentPrice() {
        return tariffAt(LocalDate.now()).getMonthlyFee();
    }

    public BigDecimal getCurrentAdherentFee() {
        return tariffAt(LocalDate.now()).getAdherentFee();
    }

    public void archive() { active = false; }

    public Long getId() { return id; }
    public String getName() { return name; }
    public int getMinAge() { return minAge; }
    public int getMaxAge() { return maxAge; }
    public FuneralService getFuneralService() { return funeralService; }
    public String getFuneralDetails() { return funeralDetails; }
    public List<PlanBenefit> getBenefits() { return List.copyOf(benefits); }
    public List<PlanTariff> getTariffs() { return List.copyOf(tariffs); }
    public boolean isActive() { return active; }
}

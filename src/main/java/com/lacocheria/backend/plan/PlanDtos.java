package com.lacocheria.backend.plan;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class PlanDtos {
    private PlanDtos() {}

    public record BenefitRequest(
            @NotNull BenefitType type,
            @NotBlank String description,
            @DecimalMin("0.00") @DecimalMax("100.00") @Digits(integer = 3, fraction = 2)
            BigDecimal discountPercent) {}

    public record DetailsRequest(
            @NotBlank String name,
            @NotNull @PositiveOrZero Integer minAge,
            @NotNull @PositiveOrZero Integer maxAge,
            @NotNull FuneralService funeralService,
            @NotBlank String funeralDetails,
            @NotNull List<@NotNull @Valid BenefitRequest> benefits) {}

    public record CreateRequest(
            @NotBlank String name,
            @NotNull @PositiveOrZero Integer minAge,
            @NotNull @PositiveOrZero Integer maxAge,
            @NotNull FuneralService funeralService,
            @NotBlank String funeralDetails,
            @NotNull List<@NotNull @Valid BenefitRequest> benefits,
            @NotNull @Valid TariffRequest tariff) {
        DetailsRequest details() {
            return new DetailsRequest(name, minAge, maxAge, funeralService, funeralDetails, benefits);
        }
    }

    public record TariffRequest(
            @NotNull LocalDate effectiveFrom,
            @NotNull @DecimalMin("0.00") @Digits(integer = 13, fraction = 2) BigDecimal monthlyFee,
            @NotNull @DecimalMin("0.00") @Digits(integer = 13, fraction = 2) BigDecimal adherentFee) {}

    public record BenefitView(BenefitType type, String description, BigDecimal discountPercent) {}
    public record TariffView(Long id, LocalDate effectiveFrom, BigDecimal monthlyFee,
                             BigDecimal adherentFee, LocalDateTime updatedAt) {
        static TariffView from(PlanTariff tariff) {
            return new TariffView(tariff.getId(), tariff.getEffectiveFrom(), tariff.getMonthlyFee(),
                    tariff.getAdherentFee(), tariff.getUpdatedAt());
        }
    }
    public record PlanView(Long id, String name, int minAge, int maxAge,
                           FuneralService funeralService, String funeralDetails,
                           List<BenefitView> benefits, List<TariffView> tariffs, boolean active) {}
}

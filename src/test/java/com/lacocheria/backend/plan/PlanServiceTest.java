package com.lacocheria.backend.plan;

import com.lacocheria.backend.plan.PlanDtos.CreateRequest;
import com.lacocheria.backend.plan.PlanDtos.PlanView;
import com.lacocheria.backend.plan.PlanDtos.TariffRequest;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:plan-service-tests;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.jwt.secret=0123456789abcdef0123456789abcdef0123456789abcdef"
})
@Transactional
class PlanServiceTest {
    @Autowired
    private PlanService service;

    @Test
    void archivedPlansRemainAvailableByIdButNotInDefaultListing() {
        PlanView laterAlphabetically = service.create(request("Zeta"));
        PlanView archived = service.create(request("Anterior"));
        PlanView active = service.create(request("Vigente"));
        service.archive(laterAlphabetically.id());
        service.archive(archived.id());

        assertThat(service.list(true)).extracting(PlanView::id).containsExactly(active.id());
        assertThat(service.list(false)).extracting(PlanView::id)
                .containsExactly(archived.id(), laterAlphabetically.id());
        assertThat(service.get(archived.id()).active()).isFalse();
    }

    private static CreateRequest request(String name) {
        return new CreateRequest(name, 0, 120, "Servicio funerario", List.of(),
                new TariffRequest(LocalDate.of(2020, 1, 1), new BigDecimal("100.00"),
                        new BigDecimal("10.00")));
    }
}

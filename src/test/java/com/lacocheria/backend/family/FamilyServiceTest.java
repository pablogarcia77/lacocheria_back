package com.lacocheria.backend.family;

import com.lacocheria.backend.plan.FuneralService;
import com.lacocheria.backend.plan.Plan;
import com.lacocheria.backend.plan.PlanRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:family-tests;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.jwt.secret=0123456789abcdef0123456789abcdef0123456789abcdef"
})
@Transactional
class FamilyServiceTest {
    @Autowired
    private FamilyService service;

    @Autowired
    private FamilyRepository families;

    @Autowired
    private PlanRepository plans;

    @Test
    void createsListsReplacesMembersAndDeletesFamilies() {
        Long planId = activePlan();
        FamilyResponse created = service.create(request(planId, titular("111"),
                member("222", FamilyRelationship.ADHERENTE, "Nieto")));
        assertThat(created.planId()).isEqualTo(planId);
        assertThat(created.members()).hasSize(2);
        assertThat(service.list()).extracting(FamilyResponse::id).contains(created.id());
        assertThat(families.findById(created.id()).orElseThrow().getAdherentCount()).isEqualTo(1);

        FamilyResponse updated = service.update(created.id(), request(planId, titular("111"),
                member("333", FamilyRelationship.CONYUGE, null)));
        assertThat(updated.members()).extracting(FamilyResponse.MemberResponse::dni)
                .containsExactlyInAnyOrder("111", "333");
        assertThat(service.get(created.id()).members()).extracting(FamilyResponse.MemberResponse::dni)
                .doesNotContain("222");
        // The replaced DNI is no longer reserved by the first family.
        FamilyResponse second = service.create(request(planId, titular("222")));
        assertThat(second.id()).isNotEqualTo(created.id());

        service.delete(created.id());
        families.flush();
        assertStatus(HttpStatus.NOT_FOUND, () -> service.get(created.id()));
        assertThat(service.list()).extracting(FamilyResponse::id).contains(second.id()).doesNotContain(created.id());
    }

    @Test
    void rejectsAbsentPlanInvalidMembershipAndDniInAnotherFamily() {
        Long planId = activePlan();
        assertStatus(HttpStatus.BAD_REQUEST, () -> service.create(request(null, titular("100"))));
        assertStatus(HttpStatus.BAD_REQUEST, () -> service.create(request(planId)));
        assertStatus(HttpStatus.BAD_REQUEST, () -> service.create(request(planId,
                member("101", FamilyRelationship.HIJO, null))));
        assertStatus(HttpStatus.BAD_REQUEST, () -> service.create(request(planId, titular("101"), titular("102"))));
        assertStatus(HttpStatus.BAD_REQUEST, () -> service.create(request(planId, titular("101"),
                member("101", FamilyRelationship.HIJO, null))));
        assertStatus(HttpStatus.BAD_REQUEST, () -> service.create(request(planId,
                new FamilyRequest.MemberRequest("101", "", "555", "Calle 1", FamilyRelationship.TITULAR, null))));
        assertStatus(HttpStatus.BAD_REQUEST, () -> service.create(request(planId,
                new FamilyRequest.MemberRequest("101", "Ana", "", "Calle 1", FamilyRelationship.TITULAR, null))));
        assertStatus(HttpStatus.BAD_REQUEST, () -> service.create(request(planId,
                new FamilyRequest.MemberRequest("101", "Ana", "555", " ", FamilyRelationship.TITULAR, null))));
        assertStatus(HttpStatus.BAD_REQUEST, () -> service.create(request(planId,
                new FamilyRequest.MemberRequest("101", "Ana", "555", "Calle 1", null, null))));
        assertStatus(HttpStatus.NOT_FOUND, () -> service.create(request(Long.MAX_VALUE, titular("101"))));

        FamilyResponse first = service.create(request(planId, titular("101")));
        assertStatus(HttpStatus.CONFLICT, () -> service.create(request(planId, titular("101"))));
        FamilyResponse second = service.create(request(planId, titular("102")));
        assertStatus(HttpStatus.CONFLICT, () -> service.update(second.id(), request(planId, titular("101"))));
        assertThat(service.get(first.id()).members()).extracting(FamilyResponse.MemberResponse::dni).containsExactly("101");
        assertThat(service.get(second.id()).members()).extracting(FamilyResponse.MemberResponse::dni).containsExactly("102");
    }

    @Test
    void archivedPlansCannotBeAssignedButExistingFamiliesMayKeepThem() {
        Long planId = activePlan();
        FamilyResponse family = service.create(request(planId, titular("300")));
        Plan plan = plans.findById(planId).orElseThrow();
        plan.archive();
        plans.flush();

        assertStatus(HttpStatus.NOT_FOUND, () -> service.create(request(planId, titular("301"))));
        FamilyResponse updated = service.update(family.id(), request(planId, titular("300"),
                member("302", FamilyRelationship.ADHERENTE, "Pareja")));
        assertThat(updated.members()).extracting(FamilyResponse.MemberResponse::relationshipDescription)
                .contains("Pareja");
    }

    private Long activePlan() {
        return plans.saveAndFlush(new Plan("Plan familiar", 0, 99, FuneralService.CREMACION,
                "Servicio completo", List.of())).getId();
    }

    private static FamilyRequest request(Long planId, FamilyRequest.MemberRequest... members) {
        return new FamilyRequest(planId, List.of(members));
    }

    private static FamilyRequest.MemberRequest titular(String dni) {
        return member(dni, FamilyRelationship.TITULAR, null);
    }

    private static FamilyRequest.MemberRequest member(String dni, FamilyRelationship relationship, String description) {
        return new FamilyRequest.MemberRequest(dni, "Ana Pérez", "555-0100", "Calle 1",
                relationship, description);
    }

    private static void assertStatus(HttpStatus status, Runnable action) {
        assertThatThrownBy(action::run).isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode()).isEqualTo(status));
    }
}

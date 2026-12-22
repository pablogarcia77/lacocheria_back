package com.lacocheria.backend.family;

import com.lacocheria.backend.billing.InstallmentRepository;
import com.lacocheria.backend.plan.PlanRepository;
import com.lacocheria.backend.plan.FuneralService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class FamilyService {
    private final FamilyRepository families;
    private final FamilyMemberRepository members;
    private final PlanRepository plans;
    private final InstallmentRepository installments;

    public FamilyService(FamilyRepository families, FamilyMemberRepository members, PlanRepository plans,
                         InstallmentRepository installments) {
        this.families = families;
        this.members = members;
        this.plans = plans;
        this.installments = installments;
    }

    @Transactional(readOnly = true)
    public List<FamilyResponse> list() {
        return families.findAll().stream().map(FamilyResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public FamilyResponse get(Long id) {
        return FamilyResponse.from(findFamily(id));
    }

    @Transactional
    public FamilyResponse create(FamilyRequest request) {
        FamilyInput input = validate(request);
        requireAvailablePlan(input.planId());
        requireUnassignedDnis(input.members(), null);

        Family family = new Family(input.planId(), input.funeralService());
        input.members().forEach(member -> family.addMember(member.dni(), member.name(), member.phone(),
                member.address(), member.birthDate(), member.relationship(), member.relationshipDescription()));
        return FamilyResponse.from(save(family));
    }

    @Transactional
    public FamilyResponse update(Long id, FamilyRequest request) {
        Family family = findFamily(id);
        FamilyInput input = validate(request);
        if (!input.planId().equals(family.getPlanId())) {
            requireAvailablePlan(input.planId());
        }
        requireUnassignedDnis(input.members(), id);

        Map<String, MemberInput> replacements = new LinkedHashMap<>();
        input.members().forEach(member -> replacements.put(member.dni(), member));
        int previousMemberCount = family.getMembers().size();
        family.getMembers().removeIf(member -> !replacements.containsKey(member.getDni()));
        if (family.getMembers().size() != previousMemberCount) {
            // Release old DNI values before inserting replacements under the global unique constraint.
            families.flush();
        }
        family.getMembers().forEach(member -> {
            MemberInput replacement = replacements.remove(member.getDni());
            member.revise(replacement.name(), replacement.phone(), replacement.address(), replacement.birthDate(),
                    replacement.relationship(), replacement.relationshipDescription());
        });
        replacements.values().forEach(member -> family.addMember(member.dni(), member.name(), member.phone(),
                member.address(), member.birthDate(), member.relationship(), member.relationshipDescription()));
        family.setPlanId(input.planId());
        family.setFuneralService(input.funeralService());
        return FamilyResponse.from(save(family));
    }

    @Transactional
    public void delete(Long id) {
        Family family = families.findLockedById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Family not found"));
        if (installments.existsByFamilyId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La familia tiene cuotas registradas y no se puede eliminar");
        }
        families.delete(family);
    }

    private Family findFamily(Long id) {
        return families.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Family not found"));
    }

    private void requireAvailablePlan(Long planId) {
        if (!plans.existsByIdAndActiveTrue(planId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Active plan not found");
        }
    }

    private void requireUnassignedDnis(List<MemberInput> incoming, Long familyId) {
        List<String> dnis = incoming.stream().map(MemberInput::dni).toList();
        if (members.findByDniIn(dnis).stream().anyMatch(member -> !member.getFamily().getId().equals(familyId))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A member DNI already belongs to another family");
        }
    }

    private Family save(Family family) {
        try {
            return families.saveAndFlush(family);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A member DNI already belongs to another family", exception);
        }
    }

    private FamilyInput validate(FamilyRequest request) {
        if (request == null || request.planId() == null || request.planId() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A plan ID is required");
        }
        if (request.funeralService() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A funeral service is required");
        }
        if (request.members() == null || request.members().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A family requires a titular and members");
        }
        List<MemberInput> normalized = new ArrayList<>();
        Set<String> seenDnis = new HashSet<>();
        int titularCount = 0;
        for (FamilyRequest.MemberRequest member : request.members()) {
            if (member == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Family members cannot be null");
            }
            String dni = required(member.dni(), "DNI", 32);
            if (!seenDnis.add(dni)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "DNI values must be unique within a family");
            }
            if (member.relationship() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Every member requires a relationship");
            }
            if (member.relationship() == FamilyRelationship.TITULAR) {
                titularCount++;
            }
            normalized.add(new MemberInput(dni, required(member.name(), "Name", 255),
                    required(member.phone(), "Phone", 255), required(member.address(), "Address", 255),
                    requiredBirthDate(member.birthDate()), member.relationship(),
                    optional(member.relationshipDescription(), 255)));
        }
        if (titularCount != 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A family requires exactly one titular");
        }
        return new FamilyInput(request.planId(), request.funeralService(), normalized);
    }

    private LocalDate requiredBirthDate(LocalDate birthDate) {
        if (birthDate == null || birthDate.isAfter(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Birth date is required and cannot be in the future");
        }
        return birthDate;
    }

    private String required(String value, String field, int maxLength) {
        if (value == null || value.isBlank() || value.strip().length() > maxLength) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " is required and must be at most " + maxLength + " characters");
        }
        return value.strip();
    }

    private String optional(String value, int maxLength) {
        if (value == null || value.isBlank()) {
            return null;
        }
        if (value.strip().length() > maxLength) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Relationship description must be at most " + maxLength + " characters");
        }
        return value.strip();
    }

    private record FamilyInput(Long planId, FuneralService funeralService, List<MemberInput> members) {
    }

    private record MemberInput(String dni, String name, String phone, String address, LocalDate birthDate,
                               FamilyRelationship relationship, String relationshipDescription) {
    }
}

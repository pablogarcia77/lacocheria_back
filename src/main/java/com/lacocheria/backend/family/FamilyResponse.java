package com.lacocheria.backend.family;

import com.lacocheria.backend.plan.FuneralService;

import java.time.LocalDate;
import java.util.List;

public record FamilyResponse(Long id, Long planId, FuneralService funeralService, List<MemberResponse> members) {
    public record MemberResponse(String dni, String name, String phone, String address, LocalDate birthDate,
                                 FamilyRelationship relationship, String relationshipDescription) {
    }

    static FamilyResponse from(Family family) {
        return new FamilyResponse(family.getId(), family.getPlanId(), family.getFuneralService(), family.getMembers().stream()
                .map(member -> new MemberResponse(member.getDni(), member.getName(), member.getPhone(),
                        member.getAddress(), member.getBirthDate(), member.getRelationship(), member.getRelationshipDescription()))
                .toList());
    }
}

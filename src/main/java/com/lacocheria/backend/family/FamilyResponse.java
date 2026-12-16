package com.lacocheria.backend.family;

import java.util.List;

public record FamilyResponse(Long id, Long planId, List<MemberResponse> members) {
    public record MemberResponse(String dni, String name, String phone, String address,
                                 FamilyRelationship relationship, String relationshipDescription) {
    }

    static FamilyResponse from(Family family) {
        return new FamilyResponse(family.getId(), family.getPlanId(), family.getMembers().stream()
                .map(member -> new MemberResponse(member.getDni(), member.getName(), member.getPhone(),
                        member.getAddress(), member.getRelationship(), member.getRelationshipDescription()))
                .toList());
    }
}

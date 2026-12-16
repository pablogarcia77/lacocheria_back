package com.lacocheria.backend.family;

import java.util.List;

public record FamilyRequest(Long planId, List<MemberRequest> members) {
    public record MemberRequest(String dni, String name, String phone, String address,
                                FamilyRelationship relationship, String relationshipDescription) {
    }
}

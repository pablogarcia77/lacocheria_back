package com.lacocheria.backend.family;

import java.time.LocalDate;
import java.util.List;

public record FamilyRequest(Long planId, List<MemberRequest> members) {
    public record MemberRequest(String dni, String name, String phone, String address, LocalDate birthDate,
                                FamilyRelationship relationship, String relationshipDescription) {
    }
}

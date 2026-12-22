package com.lacocheria.backend.family;

import com.lacocheria.backend.plan.FuneralService;

import java.time.LocalDate;
import java.util.List;

public record FamilyRequest(Long planId, FuneralService funeralService, List<MemberRequest> members) {
    public record MemberRequest(String dni, String name, String phone, String address, LocalDate birthDate,
                                FamilyRelationship relationship, String relationshipDescription) {
    }
}

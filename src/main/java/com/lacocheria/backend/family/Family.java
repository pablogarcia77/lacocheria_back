package com.lacocheria.backend.family;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;
import java.time.LocalDate;

@Entity
@Table(name = "families")
public class Family {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "plan_id", nullable = false)
    private Long planId;

    @OneToMany(mappedBy = "family", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<FamilyMember> members = new ArrayList<>();

    protected Family() {
    }

    Family(Long planId) {
        this.planId = planId;
    }

    void setPlanId(Long planId) {
        this.planId = planId;
    }

    void addMember(String dni, String name, String phone, String address, LocalDate birthDate,
                   FamilyRelationship relationship, String relationshipDescription) {
        members.add(new FamilyMember(this, dni, name, phone, address, birthDate, relationship, relationshipDescription));
    }

    public Long getId() {
        return id;
    }

    public Long getPlanId() {
        return planId;
    }

    public List<FamilyMember> getMembers() {
        return members;
    }

    public int getAdherentCount() {
        int count = 0;
        for (FamilyMember member : members) {
            if (member.getRelationship() == FamilyRelationship.ADHERENTE) {
                count++;
            }
        }
        return count;
    }
}

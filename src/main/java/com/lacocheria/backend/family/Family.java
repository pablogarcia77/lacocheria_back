package com.lacocheria.backend.family;

import com.lacocheria.backend.plan.FuneralService;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "families")
public class Family {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "plan_id", nullable = false)
    private Long planId;

    @Enumerated(EnumType.STRING)
    @Column(name = "funeral_service")
    private FuneralService funeralService;

    @OneToMany(mappedBy = "family", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<FamilyMember> members = new ArrayList<>();

    protected Family() {
    }

    Family(Long planId, FuneralService funeralService) {
        this.planId = planId;
        this.funeralService = funeralService;
    }

    void setPlanId(Long planId) {
        this.planId = planId;
    }

    void setFuneralService(FuneralService funeralService) {
        this.funeralService = funeralService;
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

    public FuneralService getFuneralService() {
        return funeralService;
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

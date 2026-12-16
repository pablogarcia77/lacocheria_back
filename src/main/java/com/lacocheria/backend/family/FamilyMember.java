package com.lacocheria.backend.family;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDate;

@Entity
@Table(name = "family_members", uniqueConstraints = @UniqueConstraint(name = "uk_family_members_dni", columnNames = "dni"))
public class FamilyMember {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "family_id", nullable = false)
    private Family family;

    @Column(nullable = false, length = 32)
    private String dni;

    @Column(nullable = false)
    private String name;

    @Column(name = "birth_date")
    private LocalDate birthDate;

    @Column(nullable = false)
    private String phone;

    @Column(nullable = false)
    private String address;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FamilyRelationship relationship;

    @Column(name = "relationship_description")
    private String relationshipDescription;

    protected FamilyMember() {
    }

    FamilyMember(Family family, String dni, String name, String phone, String address, LocalDate birthDate,
                 FamilyRelationship relationship, String relationshipDescription) {
        this.family = family;
        this.dni = dni;
        revise(name, phone, address, birthDate, relationship, relationshipDescription);
    }

    void revise(String name, String phone, String address, LocalDate birthDate,
                FamilyRelationship relationship, String relationshipDescription) {
        this.name = name;
        this.phone = phone;
        this.address = address;
        this.birthDate = birthDate;
        this.relationship = relationship;
        this.relationshipDescription = relationshipDescription;
    }

    public Long getId() {
        return id;
    }

    public String getDni() {
        return dni;
    }

    public String getName() {
        return name;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public String getPhone() {
        return phone;
    }

    public String getAddress() {
        return address;
    }

    public FamilyRelationship getRelationship() {
        return relationship;
    }

    public String getRelationshipDescription() {
        return relationshipDescription;
    }

    public Family getFamily() {
        return family;
    }
}

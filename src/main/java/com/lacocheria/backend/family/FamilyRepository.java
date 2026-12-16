package com.lacocheria.backend.family;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FamilyRepository extends JpaRepository<Family, Long> {
    @Override
    @EntityGraph(attributePaths = "members")
    List<Family> findAll();

    @Override
    @EntityGraph(attributePaths = "members")
    Optional<Family> findById(Long id);
}

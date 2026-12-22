package com.lacocheria.backend.family;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FamilyRepository extends JpaRepository<Family, Long> {
    @Override
    @EntityGraph(attributePaths = "members")
    List<Family> findAll();

    @Override
    @EntityGraph(attributePaths = "members")
    Optional<Family> findById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select family from Family family where family.id = :id")
    Optional<Family> findLockedById(@Param("id") Long id);
}

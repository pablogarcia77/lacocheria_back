package com.lacocheria.backend.billing;

import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InstallmentRepository extends JpaRepository<Installment, Long> {
    boolean existsByFamilyIdAndPeriod(Long familyId, LocalDate period);
    List<Installment> findByFamilyIdOrderByPeriodDesc(Long familyId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Installment i where i.id = :id")
    Optional<Installment> findForPayment(@Param("id") Long id);
}

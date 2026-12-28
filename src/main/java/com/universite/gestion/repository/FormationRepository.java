package com.universite.gestion.repository;

import com.universite.gestion.entity.Formation;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;

public interface FormationRepository extends JpaRepository<Formation, Long> {
    List<Formation> findByCodeContainingIgnoreCaseAndTitreContainingIgnoreCase(String code, String titre);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Formation> findForUpdateById(Long id);
}

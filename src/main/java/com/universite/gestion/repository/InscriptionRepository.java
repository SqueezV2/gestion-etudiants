package com.universite.gestion.repository;

import com.universite.gestion.entity.Inscription;
import com.universite.gestion.entity.Inscription.Statut;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InscriptionRepository extends JpaRepository<Inscription, Long> {
    List<Inscription> findByStatut(Statut statut);

    long countByFormationIdAndStatut(Long formationId, Statut statut);

    long countByFormationIdAndStatutAndIdNot(Long formationId, Statut statut, Long id);
}

package com.universite.gestion.repository;

import com.universite.gestion.model.Etudiant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface EtudiantRepository extends JpaRepository<Etudiant, Long> {
    boolean existsByEmail(String email);

    @Query("""
            select e from Etudiant e
            where lower(e.nom) like lower(concat('%', :nom, '%'))
              and (:formationId is null or exists (
                  select i.id from Inscription i
                  where i.etudiant = e and i.formation.id = :formationId))
            order by e.id
            """)
    List<Etudiant> rechercher(String nom, Long formationId);
}
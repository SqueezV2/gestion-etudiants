package com.universite.gestion.service;

import com.universite.gestion.entity.Formation;
import com.universite.gestion.entity.Inscription;
import com.universite.gestion.entity.Inscription.Statut;
import com.universite.gestion.repository.EtudiantRepository;
import com.universite.gestion.repository.FormationRepository;
import com.universite.gestion.repository.InscriptionRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@Transactional
public class InscriptionService {

    public record Demande(@NotNull @Positive Long etudiantId,
                          @NotNull @Positive Long formationId,
                          @NotNull Statut statut) {}

    public record Vue(Long id, Long etudiantId, Long formationId, Statut statut, Instant dateInscription) {
        static Vue de(Inscription i) {
            return new Vue(i.getId(), i.getEtudiant().getId(), i.getFormation().getId(),
                    i.getStatut(), i.getDateInscription());
        }
    }

    private final InscriptionRepository inscriptions;
    private final FormationRepository formations;
    private final EtudiantRepository etudiants;

    public InscriptionService(InscriptionRepository inscriptions, FormationRepository formations,
                              EtudiantRepository etudiants) {
        this.inscriptions = inscriptions;
        this.formations = formations;
        this.etudiants = etudiants;
    }

    @Transactional(readOnly = true)
    public List<Vue> lister(Statut statut) {
        var resultat = statut == null ? inscriptions.findAll() : inscriptions.findByStatut(statut);
        return resultat.stream().map(Vue::de).toList();
    }

    private Inscription trouver(Long id) {
        return inscriptions.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Inscription introuvable"));
    }

    @Transactional(readOnly = true)
    public Vue chercher(Long id) {
        return Vue.de(trouver(id));
    }

    public void supprimer(Long id) {
        inscriptions.delete(trouver(id));
    }

    // Les validations et les réductions de capacité partagent le même verrou en base.
    private Formation verrouiller(Long id) {
        return formations.findForUpdateById(id)
                .orElseThrow(() -> new EntityNotFoundException("Formation introuvable"));
    }

    public Formation verifierCapacite(Long id, int capacite) {
        Formation formation = verrouiller(id);
        if (inscriptions.countByFormationIdAndStatut(id, Statut.VALIDEE) > capacite) {
            throw new ConflitException("Capacité inférieure au nombre d'inscriptions validées");
        }
        return formation;
    }

    public Vue enregistrer(Long id, Demande demande) {
        Inscription inscription = id == null ? new Inscription() : trouver(id);
        var etudiant = etudiants.findById(demande.etudiantId())
                .orElseThrow(() -> new EntityNotFoundException("Étudiant introuvable"));
        Long formationId = demande.formationId();
        Formation formation = verrouiller(formationId);
        if (demande.statut() == Statut.VALIDEE) {
            long occupees = id == null
                    ? inscriptions.countByFormationIdAndStatut(formationId, Statut.VALIDEE)
                    : inscriptions.countByFormationIdAndStatutAndIdNot(formationId, Statut.VALIDEE, id);
            if (occupees >= formation.getCapaciteMax()) {
                throw new ConflitException("Formation complète");
            }
        }
        inscription.setEtudiant(etudiant);
        inscription.setFormation(formation);
        inscription.setStatut(demande.statut());
        return Vue.de(inscriptions.save(inscription));
    }
}

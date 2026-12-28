package com.universite.gestion;

import com.universite.gestion.entity.Formation;
import com.universite.gestion.entity.Inscription.Statut;
import com.universite.gestion.model.Etudiant;
import com.universite.gestion.repository.EtudiantRepository;
import com.universite.gestion.repository.FormationRepository;
import com.universite.gestion.repository.InscriptionRepository;
import com.universite.gestion.service.ConflitException;
import com.universite.gestion.service.InscriptionService;
import com.universite.gestion.service.InscriptionService.Demande;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class InscriptionServiceTest {

    private final FormationRepository formations = mock(FormationRepository.class);
    private final InscriptionRepository inscriptions = mock(InscriptionRepository.class);
    private final EtudiantRepository etudiants = mock(EtudiantRepository.class);
    private final InscriptionService service = new InscriptionService(inscriptions, formations, etudiants);

    @Test
    void refuseUneValidationSiLaFormationEstComplete() {
        Formation formation = new Formation();
        formation.setCapaciteMax(1);
        when(etudiants.findById(2L)).thenReturn(Optional.of(new Etudiant()));
        when(formations.findForUpdateById(1L)).thenReturn(Optional.of(formation));
        when(inscriptions.countByFormationIdAndStatut(1L, Statut.VALIDEE)).thenReturn(1L);

        assertThrows(ConflitException.class,
                () -> service.enregistrer(null, new Demande(2L, 1L, Statut.VALIDEE)));
        verify(inscriptions, never()).save(any());
    }

    @Test
    void refuseDeSupprimerDesPlacesOccupees() {
        when(formations.findForUpdateById(1L)).thenReturn(Optional.of(new Formation()));
        when(inscriptions.countByFormationIdAndStatut(1L, Statut.VALIDEE)).thenReturn(2L);
        assertThrows(ConflitException.class, () -> service.verifierCapacite(1L, 1));
    }
}

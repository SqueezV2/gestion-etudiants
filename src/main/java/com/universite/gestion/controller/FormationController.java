package com.universite.gestion.controller;

import com.universite.gestion.entity.Formation;
import com.universite.gestion.repository.FormationRepository;
import com.universite.gestion.service.InscriptionService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/formations")
public class FormationController {

    private final FormationRepository repository;
    private final InscriptionService inscriptions;

    public FormationController(FormationRepository repository, InscriptionService inscriptions) {
        this.repository = repository;
        this.inscriptions = inscriptions;
    }

    @GetMapping
    public List<Formation> lister(@RequestParam(defaultValue = "") String code,
                                  @RequestParam(defaultValue = "") String titre) {
        return repository.findByCodeContainingIgnoreCaseAndTitreContainingIgnoreCase(code, titre);
    }

    @GetMapping("/{id}")
    public Formation chercher(@PathVariable Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Formation introuvable"));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Formation creer(@Valid @RequestBody Formation details) {
        return repository.save(details);
    }

    @PutMapping("/{id}")
    @Transactional
    public Formation modifier(@PathVariable Long id, @Valid @RequestBody Formation details) {
        Formation formation = inscriptions.verifierCapacite(id, details.getCapaciteMax());
        formation.setCode(details.getCode());
        formation.setTitre(details.getTitre());
        formation.setCapaciteMax(details.getCapaciteMax());
        return formation;
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void supprimer(@PathVariable Long id) {
        repository.delete(chercher(id));
    }
}

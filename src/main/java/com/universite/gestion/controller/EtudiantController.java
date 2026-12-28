package com.universite.gestion.controller;

import com.universite.gestion.model.Etudiant;
import com.universite.gestion.repository.EtudiantRepository;
import com.universite.gestion.service.ConflitException;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/etudiants")
public class EtudiantController {

    private final EtudiantRepository repository;

    public EtudiantController(EtudiantRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<Etudiant> lister(@RequestParam(defaultValue = "") String nom,
                                 @RequestParam(required = false) Long formationId) {
        return repository.rechercher(nom, formationId);
    }

    @GetMapping("/{id}")
    public Etudiant chercher(@PathVariable Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Étudiant introuvable"));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Etudiant creer(@Valid @RequestBody Etudiant details) {
        if (repository.existsByEmail(details.getEmail())) {
            throw new ConflitException("Cet email est déjà utilisé");
        }
        return repository.save(details);
    }

    @PutMapping("/{id}")
    @Transactional
    public Etudiant modifier(@PathVariable Long id, @Valid @RequestBody Etudiant details) {
        Etudiant etudiant = chercher(id);
        etudiant.setNom(details.getNom());
        etudiant.setEmail(details.getEmail());
        return etudiant;
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void supprimer(@PathVariable Long id) {
        repository.delete(chercher(id));
    }
}

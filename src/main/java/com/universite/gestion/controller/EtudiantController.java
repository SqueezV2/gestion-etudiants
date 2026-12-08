package com.universite.gestion.controller;

import com.universite.gestion.model.Etudiant;
import com.universite.gestion.repository.EtudiantRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/etudiants")
public class EtudiantController {

    private final EtudiantRepository repository;

    public EtudiantController(EtudiantRepository repository) {
        this.repository = repository;
    }

    // 1. READ : afficher tous les étudiants
    @GetMapping
    public List<Etudiant> lister() {
        return repository.findAll();
    }

    // 2. READ : afficher un étudiant par son identifiant
    @GetMapping("/{id}")
    public ResponseEntity<Etudiant> chercher(@PathVariable Long id) {
        return repository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // 3. CREATE : ajouter un nouvel étudiant
    @PostMapping
    public ResponseEntity<Etudiant> creer(@Valid @RequestBody Etudiant etudiant) {
        if (repository.existsByEmail(etudiant.getEmail())) {
            throw new IllegalArgumentException("Cet email est déjà utilisé");
        }
        Etudiant sauvegarde = repository.save(etudiant);
        return ResponseEntity.status(HttpStatus.CREATED).body(sauvegarde);
    }

    // 4. UPDATE : modifier un étudiant existant
    @PutMapping("/{id}")
    public ResponseEntity<Etudiant> modifier(@PathVariable Long id, @Valid @RequestBody Etudiant details) {
        return repository.findById(id)
                .map(etudiant -> {
                    etudiant.setNom(details.getNom());
                    etudiant.setEmail(details.getEmail());
                    return ResponseEntity.ok(repository.save(etudiant));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    // 5. DELETE : supprimer un étudiant
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable Long id) {
        if (!repository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        repository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
package com.universite.gestion.controller;

import com.universite.gestion.entity.Inscription.Statut;
import com.universite.gestion.service.InscriptionService;
import com.universite.gestion.service.InscriptionService.Demande;
import com.universite.gestion.service.InscriptionService.Vue;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/inscriptions")
public class InscriptionController {

    private final InscriptionService service;

    public InscriptionController(InscriptionService service) {
        this.service = service;
    }

    @GetMapping
    public List<Vue> lister(@RequestParam(required = false) Statut statut) {
        return service.lister(statut);
    }

    @GetMapping("/{id}")
    public Vue chercher(@PathVariable Long id) {
        return service.chercher(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Vue creer(@Valid @RequestBody Demande demande) {
        return service.enregistrer(null, demande);
    }

    @PutMapping("/{id}")
    public Vue modifier(@PathVariable Long id, @Valid @RequestBody Demande demande) {
        return service.enregistrer(id, demande);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        service.supprimer(id);
    }
}

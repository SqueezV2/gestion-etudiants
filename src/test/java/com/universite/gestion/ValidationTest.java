package com.universite.gestion;

import com.universite.gestion.entity.Formation;
import com.universite.gestion.model.Etudiant;
import com.universite.gestion.service.InscriptionService.Demande;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ValidationTest {

    @Test
    void rejetteLesChampsVidesEtLesIdentifiantsInvalides() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            assertEquals(2, validator.validate(new Etudiant(" ", "invalide")).size());
            assertEquals(3, validator.validate(new Formation()).size());
            assertEquals(3, validator.validate(new Demande(0L, null, null)).size());
        }
    }
}

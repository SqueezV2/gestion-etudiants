package com.universite.gestion;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:uniflowapi")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UniFlowApiTest {

    private static final String ETUDIANTS = "/api/etudiants";
    private static final String FORMATIONS = "/api/formations";
    private static final String INSCRIPTIONS = "/api/inscriptions";

    @Autowired
    private MockMvc mvc;

    private long creer(String chemin, String json) throws Exception {
        var resultat = mvc.perform(post(chemin).contentType(APPLICATION_JSON).content(json))
                .andExpect(status().isCreated()).andReturn();
        return JsonMapper.shared().readTree(resultat.getResponse().getContentAsByteArray()).get("id").asLong();
    }

    @Test
    void cycleCompletAvecFiltresEtConflits() throws Exception {
        String cours = """
                {"code":"DEV","titre":"DevOps","capaciteMax":1}
                """;
        long f = creer(FORMATIONS, cours);
        long e = creer(ETUDIANTS, """
                {"nom":"Amina","email":"amina@example.org"}
                """);
        String demande = """
                {"etudiantId":%d,"formationId":%d,"statut":"EN_ATTENTE"}
                """.formatted(e, f);
        long i = creer(INSCRIPTIONS, demande);
        mvc.perform(post(INSCRIPTIONS).contentType(APPLICATION_JSON).content(demande))
                .andExpect(status().isConflict());
        mvc.perform(post(FORMATIONS).contentType(APPLICATION_JSON).content(cours))
                .andExpect(status().isConflict());
        mvc.perform(put(INSCRIPTIONS + "/" + i).contentType(APPLICATION_JSON)
                        .content(demande.replace("EN_ATTENTE", "VALIDEE")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.statut").value("VALIDEE"));
        mvc.perform(get(INSCRIPTIONS + "/" + i)).andExpect(jsonPath("$.etudiantId").value(e))
                .andExpect(jsonPath("$.formationId").value(f)).andExpect(jsonPath("$.dateInscription").exists());
        mvc.perform(get(INSCRIPTIONS + "?statut=EN_ATTENTE")).andExpect(jsonPath("$").isEmpty());
        mvc.perform(get(ETUDIANTS + "?nom=MIN&formationId=" + f)).andExpect(jsonPath("$[0].id").value(e));
        mvc.perform(get(ETUDIANTS + "?formationId=" + 9999)).andExpect(jsonPath("$").isEmpty());
        mvc.perform(put(FORMATIONS + "/" + f).contentType(APPLICATION_JSON)
                        .content(cours.replace("DevOps", "Linux"))).andExpect(status().isOk());
        mvc.perform(get(FORMATIONS + "?code=dev&titre=LIN")).andExpect(jsonPath("$[0].id").value(f));
        mvc.perform(put(ETUDIANTS + "/" + e).contentType(APPLICATION_JSON).content("""
                {"nom":"Amine","email":"amine@example.org"}
                """)).andExpect(status().isOk()).andExpect(jsonPath("$.nom").value("Amine"));
        mvc.perform(delete(ETUDIANTS + "/" + e)).andExpect(status().isConflict());
        mvc.perform(delete(FORMATIONS + "/" + f)).andExpect(status().isConflict());
        mvc.perform(delete(INSCRIPTIONS + "/" + i)).andExpect(status().isNoContent());
        mvc.perform(delete(FORMATIONS + "/" + f)).andExpect(status().isNoContent());
        mvc.perform(delete(ETUDIANTS + "/" + e)).andExpect(status().isNoContent());
        mvc.perform(get(INSCRIPTIONS + "/" + i)).andExpect(status().isNotFound());
    }

    @Test
    void uneAnnulationLibereLaPlaceEtUneMiseAJourNeComptePasDeuxFois() throws Exception {
        long f = creer(FORMATIONS, """
                {"code":"BDD","titre":"Bases de données","capaciteMax":1}
                """);
        long e1 = creer(ETUDIANTS, """
                {"nom":"Ines","email":"ines@example.org"}
                """);
        long e2 = creer(ETUDIANTS, """
                {"nom":"Ali","email":"ali@example.org"}
                """);
        String modele = """
                {"etudiantId":%d,"formationId":%d,"statut":"%s"}
                """;
        String premiere = modele.formatted(e1, f, "VALIDEE");
        String seconde = modele.formatted(e2, f, "VALIDEE");
        long i = creer(INSCRIPTIONS, premiere);
        mvc.perform(put(INSCRIPTIONS + "/" + i).contentType(APPLICATION_JSON).content(premiere))
                .andExpect(status().isOk());
        mvc.perform(post(INSCRIPTIONS).contentType(APPLICATION_JSON).content(seconde))
                .andExpect(status().isConflict());
        mvc.perform(put(INSCRIPTIONS + "/" + i).contentType(APPLICATION_JSON)
                        .content(modele.formatted(e1, f, "ANNULEE"))).andExpect(status().isOk());
        creer(INSCRIPTIONS, seconde);
    }

    @Test
    void erreursDeSaisieEtReferenceAbsente() throws Exception {
        mvc.perform(post(FORMATIONS).contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").exists());
        mvc.perform(get(INSCRIPTIONS + "?statut=INCONNU")).andExpect(status().isBadRequest());
        mvc.perform(post(INSCRIPTIONS).contentType(APPLICATION_JSON).content("""
                {"etudiantId":9999,"formationId":9999,"statut":"VALIDEE"}
                """)).andExpect(status().isNotFound());
    }

    @Test
    void sondesEtDocumentationAccessibles() throws Exception {
        for (String sonde : new String[]{"liveness", "readiness"}) {
            mvc.perform(get("/actuator/health/" + sonde)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("UP"));
        }
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/inscriptions'].post").exists());
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }
}

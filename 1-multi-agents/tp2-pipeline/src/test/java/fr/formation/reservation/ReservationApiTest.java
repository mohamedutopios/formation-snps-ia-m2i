package fr.formation.reservation;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class ReservationApiTest {

    @Autowired
    MockMvc mvc;

    private static final String D = "2030-01-15T";

    private String body(String salle, String debut, String fin, String org) {
        return "{\"salle\":" + q(salle) + ",\"debut\":" + q(debut) + ",\"fin\":" + q(fin)
                + ",\"organisateur\":" + q(org) + "}";
    }

    private String q(String s) {
        return s == null ? "null" : "\"" + s + "\"";
    }

    private ResultActions postJson(String json) throws Exception {
        return mvc.perform(post("/reservations").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions book(String salle, String debut, String fin) throws Exception {
        return postJson(body(salle, D + debut, D + fin, "alice"));
    }

    private void count(String salle, int n) throws Exception {
        mvc.perform(get("/reservations").param("salle", salle))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(n)));
    }

    // RG-01
    @Test
    void rg01_sallesPrechargeesDansLOrdre() throws Exception {
        mvc.perform(get("/salles")).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].nom").value("Ada")).andExpect(jsonPath("$[0].capacite").value(8))
                .andExpect(jsonPath("$[1].nom").value("Turing")).andExpect(jsonPath("$[1].capacite").value(12))
                .andExpect(jsonPath("$[2].nom").value("Hopper")).andExpect(jsonPath("$[2].capacite").value(4))
                .andExpect(jsonPath("$[0].length()").value(2));
    }

    @Test
    void rg01_erreur_sallesRefusePost() throws Exception {
        mvc.perform(post("/salles").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().is4xxClientError());
    }

    // RG-02
    @Test
    void rg02_creationValide201() throws Exception {
        book("Ada", "10:00:00", "11:00:00").andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.salle").value("Ada"))
                .andExpect(jsonPath("$.debut").value("2030-01-15T10:00:00"))
                .andExpect(jsonPath("$.fin").value("2030-01-15T11:00:00"))
                .andExpect(jsonPath("$.organisateur").value("alice"));
    }

    @Test
    void rg02_erreur_salleCaseSensitive404() throws Exception {
        book("ada", "10:00:00", "11:00:00").andExpect(status().isNotFound());
    }

    // RG-03
    @Test
    void rg03_idsSequentiels() throws Exception {
        book("Ada", "08:00:00", "09:00:00").andExpect(jsonPath("$.id").value(1));
        book("Ada", "09:00:00", "10:00:00").andExpect(jsonPath("$.id").value(2));
        book("Turing", "09:00:00", "10:00:00").andExpect(jsonPath("$.id").value(3));
    }

    @Test
    void rg03_erreur_idNonReutiliseApresSuppression() throws Exception {
        book("Ada", "08:00:00", "09:00:00").andExpect(jsonPath("$.id").value(1));
        mvc.perform(delete("/reservations/1")).andExpect(status().isNoContent());
        book("Ada", "08:00:00", "09:00:00").andExpect(jsonPath("$.id").value(2));
    }

    // RG-04
    @Test
    void rg04_salleInconnue404() throws Exception {
        book("Inconnue", "10:00:00", "11:00:00").andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").isString());
    }

    @Test
    void rg04_erreur_salleInconnueAvecDatesInvalides404Pas422() throws Exception {
        book("Inconnue", "11:00:00", "10:00:00").andExpect(status().isNotFound());
    }

    // RG-05
    @Test
    void rg05_finEgaleDebut422() throws Exception {
        book("Ada", "10:00:00", "10:00:00").andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").isString());
    }

    @Test
    void rg05_finAvantDebut422() throws Exception {
        book("Ada", "11:00:00", "10:00:00").andExpect(status().isUnprocessableEntity());
    }

    @Test
    void rg05_nominal_finApresDebut201() throws Exception {
        book("Ada", "10:00:00", "10:30:00").andExpect(status().isCreated());
    }

    // RG-06
    @Test
    void rg06_14min59s_422() throws Exception {
        book("Ada", "10:00:00", "10:14:59").andExpect(status().isUnprocessableEntity());
    }

    @Test
    void rg06_15minPile_201() throws Exception {
        book("Ada", "10:00:00", "10:15:00").andExpect(status().isCreated());
    }

    // RG-07
    @Test
    void rg07_8h00min01s_422() throws Exception {
        book("Ada", "08:00:00", "16:00:01").andExpect(status().isUnprocessableEntity());
    }

    @Test
    void rg07_8hPile_201() throws Exception {
        book("Ada", "08:00:00", "16:00:00").andExpect(status().isCreated());
    }

    // RG-08
    private void seed() throws Exception {
        book("Ada", "10:00:00", "12:00:00").andExpect(status().isCreated());
    }

    @Test
    void rg08_chevauchementDebutInterieur409() throws Exception {
        seed();
        book("Ada", "11:00:00", "13:00:00").andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").isString());
    }

    @Test
    void rg08_chevauchementFinInterieure409() throws Exception {
        seed();
        book("Ada", "09:00:00", "11:00:00").andExpect(status().isConflict());
    }

    @Test
    void rg08_inclusion409() throws Exception {
        seed();
        book("Ada", "10:30:00", "11:30:00").andExpect(status().isConflict());
    }

    @Test
    void rg08_englobement409() throws Exception {
        seed();
        book("Ada", "09:00:00", "13:00:00").andExpect(status().isConflict());
    }

    @Test
    void rg08_identique409() throws Exception {
        seed();
        book("Ada", "10:00:00", "12:00:00").andExpect(status().isConflict());
    }

    // RG-09
    @Test
    void rg09_bordABordAvant201() throws Exception {
        seed();
        book("Ada", "09:00:00", "10:00:00").andExpect(status().isCreated());
    }

    @Test
    void rg09_bordABordApres201() throws Exception {
        seed();
        book("Ada", "12:00:00", "13:00:00").andExpect(status().isCreated());
    }

    @Test
    void rg09_erreur_empietementUneSeconde409() throws Exception {
        seed();
        book("Ada", "09:00:00", "10:00:01").andExpect(status().isConflict());
    }

    // RG-10
    @Test
    void rg10_memeCreneauAutreSalle201() throws Exception {
        seed();
        book("Turing", "10:00:00", "12:00:00").andExpect(status().isCreated());
    }

    @Test
    void rg10_erreur_memeCreneauMemeSalle409() throws Exception {
        seed();
        book("Ada", "10:00:00", "12:00:00").andExpect(status().isConflict());
    }

    // RG-11
    @Test
    void rg11_422PrioritaireSur409() throws Exception {
        seed();
        // chevauche mais durée 10 min
        book("Ada", "10:30:00", "10:40:00").andExpect(status().isUnprocessableEntity());
    }

    @Test
    void rg11_400PrioritaireSur404() throws Exception {
        postJson(body("Inconnue", null, D + "10:00:00", "alice")).andExpect(status().isBadRequest());
    }

    @Test
    void rg11_422NeConsommePasDId() throws Exception {
        book("Ada", "10:00:00", "10:00:00").andExpect(status().isUnprocessableEntity());
        book("Ada", "10:00:00", "11:00:00").andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(1));
    }

    // RG-12
    @Test
    void rg12_corpsAbsent400() throws Exception {
        mvc.perform(post("/reservations").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").isString());
    }

    @Test
    void rg12_jsonMalforme400() throws Exception {
        postJson("{\"salle\":").andExpect(status().isBadRequest());
    }

    @Test
    void rg12_champManquant400() throws Exception {
        postJson("{\"salle\":\"Ada\",\"debut\":\"" + D + "10:00:00\",\"fin\":\"" + D + "11:00:00\"}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void rg12_champsNullOuVides400() throws Exception {
        postJson(body(null, D + "10:00:00", D + "11:00:00", "a")).andExpect(status().isBadRequest());
        postJson(body("Ada", null, D + "11:00:00", "a")).andExpect(status().isBadRequest());
        postJson(body("Ada", D + "10:00:00", null, "a")).andExpect(status().isBadRequest());
        postJson(body("Ada", D + "10:00:00", D + "11:00:00", null)).andExpect(status().isBadRequest());
        postJson(body("", D + "10:00:00", D + "11:00:00", "a")).andExpect(status().isBadRequest());
        postJson(body("Ada", D + "10:00:00", D + "11:00:00", "")).andExpect(status().isBadRequest());
        postJson(body("Ada", D + "10:00:00", D + "11:00:00", "   ")).andExpect(status().isBadRequest());
    }

    @Test
    void rg12_dateSansHeure400() throws Exception {
        postJson(body("Ada", "2030-01-15", D + "11:00:00", "a")).andExpect(status().isBadRequest());
    }

    @Test
    void rg12_dateAvecSuffixeZ400() throws Exception {
        postJson(body("Ada", "2030-01-15T10:00:00Z", "2030-01-15T11:00:00Z", "a"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rg12_dateNonParsable400() throws Exception {
        postJson(body("Ada", "pas-une-date", D + "11:00:00", "a")).andExpect(status().isBadRequest());
    }

    // RG-13
    @Test
    void rg13_triParDebutEtFiltreParSalle() throws Exception {
        book("Ada", "14:00:00", "15:00:00");
        book("Ada", "08:00:00", "09:00:00");
        book("Ada", "11:00:00", "12:00:00");
        book("Turing", "07:00:00", "08:00:00");
        mvc.perform(get("/reservations").param("salle", "Ada")).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].debut").value(D + "08:00:00"))
                .andExpect(jsonPath("$[1].debut").value(D + "11:00:00"))
                .andExpect(jsonPath("$[2].debut").value(D + "14:00:00"))
                .andExpect(jsonPath("$[0].salle").value("Ada"))
                .andExpect(jsonPath("$[2].salle").value("Ada"));
    }

    @Test
    void rg13_erreur_reservationAutreSalleInvisible() throws Exception {
        book("Turing", "07:00:00", "08:00:00");
        count("Ada", 0);
        count("Turing", 1);
    }

    // RG-14
    @Test
    void rg14_sansReservationTableauVide() throws Exception {
        mvc.perform(get("/reservations").param("salle", "Hopper")).andExpect(status().isOk())
                .andExpect(content().json("[]", true));
    }

    @Test
    void rg14_erreur_nonVideApresCreation() throws Exception {
        book("Hopper", "10:00:00", "11:00:00");
        count("Hopper", 1);
    }

    // RG-15
    @Test
    void rg15_salleInconnue404() throws Exception {
        mvc.perform(get("/reservations").param("salle", "Inconnue")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").isString());
    }

    @Test
    void rg15_parametreAbsent400() throws Exception {
        mvc.perform(get("/reservations")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isString());
    }

    @Test
    void rg15_nominal_salleConnue200() throws Exception {
        mvc.perform(get("/reservations").param("salle", "Ada")).andExpect(status().isOk());
    }

    // RG-16
    @Test
    void rg16_suppression204EtDisparition() throws Exception {
        book("Ada", "10:00:00", "11:00:00");
        mvc.perform(delete("/reservations/1")).andExpect(status().isNoContent())
                .andExpect(content().string(""));
        count("Ada", 0);
    }

    @Test
    void rg16_erreur_autresReservationsConservees() throws Exception {
        book("Ada", "10:00:00", "11:00:00");
        book("Ada", "12:00:00", "13:00:00");
        mvc.perform(delete("/reservations/1")).andExpect(status().isNoContent());
        count("Ada", 1);
    }

    // RG-17
    @Test
    void rg17_idInconnu404() throws Exception {
        mvc.perform(delete("/reservations/999")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").isString());
    }

    @Test
    void rg17_deuxFoisLeMemeId204Puis404() throws Exception {
        book("Ada", "10:00:00", "11:00:00");
        mvc.perform(delete("/reservations/1")).andExpect(status().isNoContent());
        mvc.perform(delete("/reservations/1")).andExpect(status().isNotFound());
    }

    @Test
    void rg17_idNonNumerique400() throws Exception {
        mvc.perform(delete("/reservations/abc")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isString());
    }

    // RG-18
    @Test
    void rg18_creneauLibereReservable() throws Exception {
        book("Ada", "10:00:00", "11:00:00");
        book("Ada", "10:00:00", "11:00:00").andExpect(status().isConflict());
        mvc.perform(delete("/reservations/1")).andExpect(status().isNoContent());
        book("Ada", "10:00:00", "11:00:00").andExpect(status().isCreated());
    }

    @Test
    void rg18_erreur_creneauNonLibereSiIdInconnu() throws Exception {
        book("Ada", "10:00:00", "11:00:00");
        mvc.perform(delete("/reservations/42")).andExpect(status().isNotFound());
        book("Ada", "10:00:00", "11:00:00").andExpect(status().isConflict());
    }

    // RG-19
    @Test
    void rg19_refusNonStockes() throws Exception {
        seed();
        book("Inconnue", "10:00:00", "11:00:00").andExpect(status().isNotFound());
        book("Ada", "13:00:00", "13:00:00").andExpect(status().isUnprocessableEntity());
        book("Ada", "11:00:00", "13:00:00").andExpect(status().isConflict());
        postJson("{bad").andExpect(status().isBadRequest());
        count("Ada", 1);
        count("Turing", 0);
    }

    @Test
    void rg19_nominal_acceptee_estStockee() throws Exception {
        book("Ada", "10:00:00", "11:00:00").andExpect(status().isCreated());
        count("Ada", 1);
    }
}

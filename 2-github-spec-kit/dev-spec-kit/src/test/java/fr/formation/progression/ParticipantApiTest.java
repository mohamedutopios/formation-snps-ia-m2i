package fr.formation.progression;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class ParticipantApiTest {

    @Autowired
    private MockMvc mockMvc;

    private ResultActions inscrire(String jsonBody) throws Exception {
        return mockMvc.perform(post("/participants")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonBody));
    }

    private void inscrireN(int n) throws Exception {
        for (int i = 1; i <= n; i++) {
            inscrire("{\"nom\":\"Participant " + i + "\",\"email\":\"p" + i + "@exemple.fr\"}")
                    .andExpect(status().isCreated());
        }
    }

    @Test
    @DisplayName("FR-001 : inscrire un participant avec nom et e-mail")
    void inscrireAvecNomEtEmail() throws Exception {
        inscrire("{\"nom\":\"Alice Martin\",\"email\":\"alice@exemple.fr\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.nom", is("Alice Martin")))
                .andExpect(jsonPath("$.email", is("alice@exemple.fr")));
    }

    @Test
    @DisplayName("FR-002 : refuser un nom vide")
    void refuserNomVide() throws Exception {
        inscrire("{\"nom\":\"\",\"email\":null}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Le nom est obligatoire")));
    }

    @Test
    @DisplayName("FR-002 : refuser un nom absent")
    void refuserNomAbsent() throws Exception {
        inscrire("{\"email\":\"a@b.fr\"}")
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("FR-002 : refuser un nom composé d'espaces, liste inchangée")
    void refuserNomEspaces() throws Exception {
        inscrire("{\"nom\":\"   \"}")
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/participants"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @DisplayName("FR-002 : refuser une demande illisible comme un nom absent")
    void refuserDemandeIllisible() throws Exception {
        inscrire("{")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Le nom est obligatoire")));
        mockMvc.perform(post("/participants"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Le nom est obligatoire")));
    }

    @Test
    @DisplayName("FR-003 : inscrire un participant sans e-mail")
    void inscrireSansEmail() throws Exception {
        inscrire("{\"nom\":\"Bob Durand\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nom", is("Bob Durand")))
                .andExpect(jsonPath("$.email", is(nullValue())));
    }

    @Test
    @DisplayName("FR-004 : attribuer des identifiants uniques")
    void identifiantsUniques() throws Exception {
        String premier = inscrire("{\"nom\":\"Alice\"}")
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String second = inscrire("{\"nom\":\"Alice\"}")
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        org.junit.jupiter.api.Assertions.assertNotEquals(premier, second);
        inscrire("{\"nom\":\"Carl\"}")
                .andExpect(jsonPath("$.id", is(3)));
    }

    @Test
    @DisplayName("FR-005 : lister les inscrits dans l'ordre d'inscription")
    void listerDansLOrdre() throws Exception {
        inscrire("{\"nom\":\"Alice\",\"email\":\"a@exemple.fr\"}");
        inscrire("{\"nom\":\"Bob\"}");
        inscrire("{\"nom\":\"Carl\",\"email\":\"c@exemple.fr\"}");
        mockMvc.perform(get("/participants"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].id", is(1)))
                .andExpect(jsonPath("$[0].nom", is("Alice")))
                .andExpect(jsonPath("$[0].email", is("a@exemple.fr")))
                .andExpect(jsonPath("$[1].id", is(2)))
                .andExpect(jsonPath("$[1].nom", is("Bob")))
                .andExpect(jsonPath("$[1].email", is(nullValue())))
                .andExpect(jsonPath("$[2].id", is(3)))
                .andExpect(jsonPath("$[2].nom", is("Carl")));
    }

    @Test
    @DisplayName("FR-006 : liste vide sans inscrit")
    void listeVide() throws Exception {
        mockMvc.perform(get("/participants"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @DisplayName("FR-008 : accepter la 20e inscription")
    void accepterVingtieme() throws Exception {
        inscrireN(19);
        inscrire("{\"nom\":\"Vingtième\"}")
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("FR-007 : refuser la 21e inscription")
    void refuserVingtEtUnieme() throws Exception {
        inscrireN(20);
        inscrire("{\"nom\":\"Vingt et unième\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", is("La session est complète")));
        mockMvc.perform(get("/participants"))
                .andExpect(jsonPath("$", hasSize(20)));
    }

    @Test
    @DisplayName("FR-002 : refuser un nom invalide même si la session est complète")
    void nomInvalideSessionComplete() throws Exception {
        inscrireN(20);
        inscrire("{\"nom\":\" \"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Le nom est obligatoire")));
        mockMvc.perform(get("/participants"))
                .andExpect(jsonPath("$", hasSize(20)));
    }

    @Test
    @DisplayName("FR-007 : une seule inscription simultanée obtient la dernière place")
    void inscriptionsSimultanees() throws Exception {
        inscrireN(19);
        int threads = 5;
        CountDownLatch depart = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        try {
            List<Future<Integer>> resultats = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                final int numero = i;
                resultats.add(executor.submit(() -> {
                    depart.await();
                    return inscrire("{\"nom\":\"Concurrent " + numero + "\"}")
                            .andReturn().getResponse().getStatus();
                }));
            }
            depart.countDown();
            int crees = 0;
            int refuses = 0;
            for (Future<Integer> resultat : resultats) {
                int code = resultat.get();
                if (code == 201) {
                    crees++;
                } else if (code == 409) {
                    refuses++;
                }
            }
            org.junit.jupiter.api.Assertions.assertEquals(1, crees);
            org.junit.jupiter.api.Assertions.assertEquals(4, refuses);
        } finally {
            executor.shutdownNow();
        }
        mockMvc.perform(get("/participants"))
                .andExpect(jsonPath("$", hasSize(20)));
    }

    @Test
    @DisplayName("FR-009 : retirer un participant inscrit")
    void retirerInscrit() throws Exception {
        inscrire("{\"nom\":\"Alice\"}").andExpect(status().isCreated());
        mockMvc.perform(delete("/participants/1"))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/participants"))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @DisplayName("FR-010 : refuser le retrait d'un participant inconnu")
    void retirerInconnu() throws Exception {
        inscrire("{\"nom\":\"Alice\"}").andExpect(status().isCreated());
        mockMvc.perform(delete("/participants/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", is("Le participant n'existe pas")));
        mockMvc.perform(get("/participants"))
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    @DisplayName("FR-010 : traiter un identifiant sans sens comme un participant inconnu")
    void retirerIdentifiantSansSens() throws Exception {
        inscrire("{\"nom\":\"Alice\"}").andExpect(status().isCreated());
        mockMvc.perform(delete("/participants/abc"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", is("Le participant n'existe pas")));
        mockMvc.perform(get("/participants"))
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    @DisplayName("FR-011 : libérer la place après un retrait")
    void libererPlace() throws Exception {
        inscrireN(20);
        mockMvc.perform(delete("/participants/5"))
                .andExpect(status().isNoContent());
        inscrire("{\"nom\":\"Nouveau\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", is(21)));
    }
}

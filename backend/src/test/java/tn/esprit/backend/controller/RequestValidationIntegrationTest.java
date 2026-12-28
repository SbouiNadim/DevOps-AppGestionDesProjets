package tn.esprit.backend.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Incomplete request bodies: a missing id is refused, an empty reference means "no link".
 */
@SpringBootTest
@AutoConfigureMockMvc
class RequestValidationIntegrationTest {

    @Autowired MockMvc mvc;

    @ParameterizedTest
    @ValueSource(strings = {"/entreprise/update", "/equipe/update", "/projet/update", "/projet-detaille/update"})
    void updateWithoutIdReturns400(String url) throws Exception {
        mvc.perform(put(url).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void equipeWithEmptyEntrepriseReferenceHasNoEntreprise() throws Exception {
        mvc.perform(post("/equipe/add").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Team\",\"entreprise\":{}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nom").value("Team"))
                .andExpect(jsonPath("$.entreprise").doesNotExist());
    }

    @Test
    void projetDetailleWithEmptyProjetReferenceHasNoProjet() throws Exception {
        mvc.perform(post("/projet-detaille/add").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"d\",\"projet\":{}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("d"))
                .andExpect(jsonPath("$.projet").doesNotExist());
    }
}

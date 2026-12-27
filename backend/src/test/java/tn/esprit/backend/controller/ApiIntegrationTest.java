package tn.esprit.backend.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * End-to-end tests of the REST API against the in-memory H2 database.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ApiIntegrationTest {

    @Autowired MockMvc mvc;

    private long createProjet(String sujet) throws Exception {
        MvcResult r = mvc.perform(post("/projet/add").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sujet\":\"" + sujet + "\"}"))
                .andExpect(status().isOk()).andReturn();
        return ((Number) JsonPath.read(r.getResponse().getContentAsString(), "$.id")).longValue();
    }

    @Test
    void projetDetailleKeepsItsProjetLink() throws Exception {
        long projetId = createProjet("Pipeline");

        mvc.perform(post("/projet-detaille/add").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"d\",\"technologie\":\"Java\",\"coutProvisoire\":10,"
                                + "\"dateDebut\":\"2026-01-01\",\"projet\":{\"id\":" + projetId + "}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projet.id").value(projetId));
    }

    @Test
    void unknownIdReturns404() throws Exception {
        mvc.perform(get("/entreprise/get/123456")).andExpect(status().isNotFound());
        mvc.perform(put("/equipe/assign-projet/123456/1")).andExpect(status().isNotFound());
    }

    @Test
    void deletingAProjetUsedByAnEquipeWorks() throws Exception {
        long projetId = createProjet("A supprimer");
        MvcResult r = mvc.perform(post("/equipe/add").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Team\",\"specialite\":\"Ops\"}"))
                .andExpect(status().isOk()).andReturn();
        long equipeId = ((Number) JsonPath.read(r.getResponse().getContentAsString(), "$.id")).longValue();
        mvc.perform(put("/equipe/assign-projet/" + equipeId + "/" + projetId)).andExpect(status().isOk());

        mvc.perform(delete("/projet/delete/" + projetId)).andExpect(status().isOk());
        mvc.perform(get("/projet/get/" + projetId)).andExpect(status().isNotFound());
    }
}

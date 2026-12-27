package tn.esprit.backend.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Full CRUD cycle (add, get, all, update, delete) on every REST resource, against H2.
 */
@SpringBootTest
@AutoConfigureMockMvc
class CrudApiIntegrationTest {

    @Autowired MockMvc mvc;

    private long create(String url, String json) throws Exception {
        String body = mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private void update(String url, String json) throws Exception {
        mvc.perform(put(url).contentType(MediaType.APPLICATION_JSON).content(json)).andExpect(status().isOk());
    }

    @Test
    void entrepriseCrud() throws Exception {
        long id = create("/entreprise/add", "{\"nom\":\"ESPRIT\",\"adresse\":\"Ariana\"}");
        mvc.perform(get("/entreprise/get/" + id)).andExpect(jsonPath("$.nom").value("ESPRIT"));
        mvc.perform(get("/entreprise/all")).andExpect(jsonPath("$[*].id", hasItem((int) id)));
        update("/entreprise/update", "{\"id\":" + id + ",\"nom\":\"ESPRIT Tech\",\"adresse\":\"Tunis\"}");
        mvc.perform(get("/entreprise/get/" + id)).andExpect(jsonPath("$.adresse").value("Tunis"));
        mvc.perform(delete("/entreprise/delete/" + id)).andExpect(status().isOk());
        mvc.perform(get("/entreprise/get/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void equipeCrudAndAssignments() throws Exception {
        long ent = create("/entreprise/add", "{\"nom\":\"E1\",\"adresse\":\"A\"}");
        long ent2 = create("/entreprise/add", "{\"nom\":\"E2\",\"adresse\":\"B\"}");
        long proj = create("/projet/add", "{\"sujet\":\"P\"}");
        long id = create("/equipe/add", "{\"nom\":\"Team\",\"specialite\":\"Dev\",\"entreprise\":{\"id\":" + ent + "}}");

        mvc.perform(get("/equipe/get/" + id)).andExpect(jsonPath("$.entreprise.nom").value("E1"));
        mvc.perform(get("/equipe/all")).andExpect(jsonPath("$[*].id", hasItem((int) id)));
        mvc.perform(get("/equipe/by-entreprise/" + ent)).andExpect(jsonPath("$[*].id", hasItem((int) id)));

        mvc.perform(put("/equipe/assign-entreprise/" + id + "/" + ent2)).andExpect(jsonPath("$.entreprise.id").value(ent2));
        mvc.perform(put("/equipe/assign-projet/" + id + "/" + proj)).andExpect(status().isOk());
        update("/equipe/update", "{\"id\":" + id + ",\"nom\":\"Team 2\",\"specialite\":\"Ops\"}");
        mvc.perform(get("/equipe/get/" + id))
                .andExpect(jsonPath("$.nom").value("Team 2"))
                .andExpect(jsonPath("$.entreprise").doesNotExist());

        // Deleting a company detaches its teams instead of failing on the foreign key
        update("/equipe/update", "{\"id\":" + id + ",\"nom\":\"Team 2\",\"specialite\":\"Ops\",\"entreprise\":{\"id\":" + ent + "}}");
        mvc.perform(delete("/entreprise/delete/" + ent)).andExpect(status().isOk());
        mvc.perform(get("/equipe/get/" + id)).andExpect(jsonPath("$.entreprise").doesNotExist());

        mvc.perform(delete("/equipe/delete/" + id)).andExpect(status().isOk());
        mvc.perform(get("/equipe/get/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void projetCrud() throws Exception {
        long id = create("/projet/add", "{\"sujet\":\"Kubernetes\"}");
        mvc.perform(get("/projet/all")).andExpect(jsonPath("$[*].id", hasItem((int) id)));
        update("/projet/update", "{\"id\":" + id + ",\"sujet\":\"Minikube\"}");
        mvc.perform(get("/projet/get/" + id)).andExpect(jsonPath("$.sujet").value("Minikube"));
        mvc.perform(delete("/projet/delete/" + id)).andExpect(status().isOk());
    }

    @Test
    void projetDetailleCrudAndAssignment() throws Exception {
        long p1 = create("/projet/add", "{\"sujet\":\"P1\"}");
        long p2 = create("/projet/add", "{\"sujet\":\"P2\"}");
        long id = create("/projet-detaille/add", "{\"description\":\"d\",\"technologie\":\"Java\","
                + "\"coutProvisoire\":100,\"dateDebut\":\"2026-01-01\"}");

        mvc.perform(get("/projet-detaille/get/" + id)).andExpect(jsonPath("$.projet").doesNotExist());
        mvc.perform(get("/projet-detaille/all")).andExpect(jsonPath("$[*].id", hasItem((int) id)));
        mvc.perform(put("/projet-detaille/assign-projet/" + id + "/" + p1)).andExpect(jsonPath("$.projet.id").value(p1));
        mvc.perform(get("/projet-detaille/by-projet/" + p1)).andExpect(jsonPath("$[*].id", hasItem((int) id)));

        update("/projet-detaille/update", "{\"id\":" + id + ",\"description\":\"d2\",\"technologie\":\"Docker\","
                + "\"coutProvisoire\":250.5,\"dateDebut\":\"2026-02-01\",\"projet\":{\"id\":" + p2 + "}}");
        mvc.perform(get("/projet-detaille/get/" + id))
                .andExpect(jsonPath("$.technologie").value("Docker"))
                .andExpect(jsonPath("$.projet.id").value(p2));

        // Deleting a project detaches its details
        mvc.perform(delete("/projet/delete/" + p2)).andExpect(status().isOk());
        mvc.perform(get("/projet-detaille/get/" + id)).andExpect(jsonPath("$.projet").doesNotExist());

        mvc.perform(delete("/projet-detaille/delete/" + id)).andExpect(status().isOk());
        mvc.perform(get("/projet-detaille/get/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void invalidReferencesAreRejected() throws Exception {
        mvc.perform(put("/entreprise/update").contentType(MediaType.APPLICATION_JSON).content("{\"nom\":\"x\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/equipe/add").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"x\",\"entreprise\":{\"id\":987654}}"))
                .andExpect(status().isNotFound());
        mvc.perform(post("/projet-detaille/add").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"x\",\"projet\":{\"id\":987654}}"))
                .andExpect(status().isNotFound());
        mvc.perform(put("/projet-detaille/assign-projet/987654/1")).andExpect(status().isNotFound());
        mvc.perform(put("/equipe/assign-entreprise/987654/1")).andExpect(status().isNotFound());
        mvc.perform(delete("/projet/delete/987654")).andExpect(status().isNotFound());
        mvc.perform(get("/equipe/get/987654")).andExpect(status().isNotFound());
    }
}

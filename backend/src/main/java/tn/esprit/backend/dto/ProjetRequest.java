package tn.esprit.backend.dto;

import tn.esprit.backend.entity.Projet;

/** Body of POST /projet/add and PUT /projet/update. */
public record ProjetRequest(Long id, String sujet) {

    public Projet toEntity() {
        return Projet.builder().id(id).sujet(sujet).build();
    }
}

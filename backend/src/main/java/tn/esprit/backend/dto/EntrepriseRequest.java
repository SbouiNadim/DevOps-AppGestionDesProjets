package tn.esprit.backend.dto;

import tn.esprit.backend.entity.Entreprise;

/** Body of POST /entreprise/add and PUT /entreprise/update (only the fields a client may set). */
public record EntrepriseRequest(Long id, String nom, String adresse) {

    public Entreprise toEntity() {
        return Entreprise.builder().id(id).nom(nom).adresse(adresse).build();
    }
}

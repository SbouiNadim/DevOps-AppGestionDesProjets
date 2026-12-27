package tn.esprit.backend.dto;

import tn.esprit.backend.entity.Projet;
import tn.esprit.backend.entity.ProjetDetaille;

import java.time.LocalDate;

/** Body of POST /projet-detaille/add and PUT /projet-detaille/update. */
public record ProjetDetailleRequest(Long id, String description, String technologie,
                                    Double coutProvisoire, LocalDate dateDebut, RefId projet) {

    public ProjetDetaille toEntity() {
        Projet ref = (projet == null || projet.id() == null) ? null : Projet.builder().id(projet.id()).build();
        return ProjetDetaille.builder().id(id).description(description).technologie(technologie)
                .coutProvisoire(coutProvisoire).dateDebut(dateDebut).projet(ref).build();
    }
}

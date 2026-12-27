package tn.esprit.backend.dto;

import tn.esprit.backend.entity.Entreprise;
import tn.esprit.backend.entity.Equipe;

/** Body of POST /equipe/add and PUT /equipe/update. Projects are assigned with /equipe/assign-projet. */
public record EquipeRequest(Long id, String nom, String specialite, RefId entreprise) {

    public Equipe toEntity() {
        Entreprise ref = (entreprise == null || entreprise.id() == null)
                ? null : Entreprise.builder().id(entreprise.id()).build();
        return Equipe.builder().id(id).nom(nom).specialite(specialite).entreprise(ref).build();
    }
}

package tn.esprit.backend.service.impl;

import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.backend.entity.Entreprise;
import tn.esprit.backend.entity.Equipe;
import tn.esprit.backend.entity.Projet;
import tn.esprit.backend.repository.EntrepriseRepository;
import tn.esprit.backend.repository.EquipeRepository;
import tn.esprit.backend.repository.ProjetRepository;
import tn.esprit.backend.service.IEquipeService;

import java.util.List;

@Service
@AllArgsConstructor
public class EquipeServiceImpl implements IEquipeService {

    EquipeRepository equipeRepository;
    EntrepriseRepository entrepriseRepository;
    ProjetRepository projetRepository;

    @Override
    public Equipe addEquipe(Equipe equipe) {
        equipe.setId(null);
        equipe.setEntreprise(resolveEntreprise(equipe.getEntreprise()));
        return equipeRepository.save(equipe);
    }

    @Override
    @Transactional
    public Equipe updateEquipe(Equipe equipe) {
        // Load the stored team so its project assignments (not sent by the client) are kept
        Equipe existing = getEquipeById(equipe.getId());
        existing.setNom(equipe.getNom());
        existing.setSpecialite(equipe.getSpecialite());
        existing.setEntreprise(resolveEntreprise(equipe.getEntreprise()));
        return equipeRepository.save(existing);
    }

    @Override
    public void deleteEquipe(Long id) {
        equipeRepository.delete(getEquipeById(id));
    }

    @Override
    public Equipe getEquipeById(Long id) {
        if (id == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "id manquant");
        }
        return equipeRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Equipe introuvable : " + id));
    }

    @Override
    public List<Equipe> getAllEquipes() {
        return equipeRepository.findAll();
    }

    @Override
    public List<Equipe> getEquipesByEntreprise(Long entrepriseId) {
        return equipeRepository.findByEntrepriseId(entrepriseId);
    }

    @Override
    @Transactional
    public Equipe assignEquipeToEntreprise(Long equipeId, Long entrepriseId) {
        Equipe equipe = getEquipeById(equipeId);
        equipe.setEntreprise(findEntreprise(entrepriseId));
        return equipeRepository.save(equipe);
    }

    @Override
    @Transactional
    public Equipe assignEquipeToProjet(Long equipeId, Long projetId) {
        Equipe equipe = getEquipeById(equipeId);
        Projet projet = projetRepository.findById(projetId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Projet introuvable : " + projetId));
        if (!equipe.getProjets().contains(projet)) {
            equipe.getProjets().add(projet);
        }
        return equipeRepository.save(equipe);
    }

    private Entreprise resolveEntreprise(Entreprise ref) {
        return (ref == null || ref.getId() == null) ? null : findEntreprise(ref.getId());
    }

    private Entreprise findEntreprise(Long id) {
        return entrepriseRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Entreprise introuvable : " + id));
    }
}

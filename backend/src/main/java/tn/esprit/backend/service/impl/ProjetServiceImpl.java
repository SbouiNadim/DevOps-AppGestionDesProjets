package tn.esprit.backend.service.impl;

import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.backend.entity.Projet;
import tn.esprit.backend.repository.EquipeRepository;
import tn.esprit.backend.repository.ProjetDetailleRepository;
import tn.esprit.backend.repository.ProjetRepository;
import tn.esprit.backend.service.IProjetService;

import java.util.List;

@Service
@AllArgsConstructor
public class ProjetServiceImpl implements IProjetService {

    ProjetRepository projetRepository;
    EquipeRepository equipeRepository;
    ProjetDetailleRepository projetDetailleRepository;

    @Override
    public Projet addProjet(Projet projet) {
        projet.setId(null);
        return projetRepository.save(projet);
    }

    @Override
    @Transactional
    public Projet updateProjet(Projet projet) {
        Projet existing = getProjetById(projet.getId());
        existing.setSujet(projet.getSujet());
        return projetRepository.save(existing);
    }

    @Override
    @Transactional
    public void deleteProjet(Long id) {
        Projet projet = getProjetById(id);
        // Remove the links that point to this project, otherwise the foreign keys block the delete
        equipeRepository.findAll().forEach(e -> e.getProjets().remove(projet));
        projetDetailleRepository.findByProjetId(id).forEach(pd -> pd.setProjet(null));
        projetRepository.delete(projet);
    }

    @Override
    public Projet getProjetById(Long id) {
        if (id == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "id manquant");
        }
        return projetRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Projet introuvable : " + id));
    }

    @Override
    public List<Projet> getAllProjets() {
        return projetRepository.findAll();
    }
}

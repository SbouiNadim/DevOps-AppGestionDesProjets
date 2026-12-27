package tn.esprit.backend.service.impl;

import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.backend.entity.Entreprise;
import tn.esprit.backend.repository.EntrepriseRepository;
import tn.esprit.backend.repository.EquipeRepository;
import tn.esprit.backend.service.IEntrepriseService;

import java.util.List;

@Service
@AllArgsConstructor
public class EntrepriseServiceImpl implements IEntrepriseService {

    EntrepriseRepository entrepriseRepository;
    EquipeRepository equipeRepository;

    @Override
    public Entreprise addEntreprise(Entreprise entreprise) {
        entreprise.setId(null);
        return entrepriseRepository.save(entreprise);
    }

    @Override
    @Transactional
    public Entreprise updateEntreprise(Entreprise entreprise) {
        Entreprise existing = getEntrepriseById(entreprise.getId());
        existing.setNom(entreprise.getNom());
        existing.setAdresse(entreprise.getAdresse());
        return entrepriseRepository.save(existing);
    }

    @Override
    @Transactional
    public void deleteEntreprise(Long id) {
        Entreprise entreprise = getEntrepriseById(id);
        // Detach the teams first, otherwise the foreign key blocks the delete
        equipeRepository.findByEntrepriseId(id).forEach(e -> e.setEntreprise(null));
        entrepriseRepository.delete(entreprise);
    }

    @Override
    public Entreprise getEntrepriseById(Long id) {
        if (id == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "id manquant");
        }
        return entrepriseRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Entreprise introuvable : " + id));
    }

    @Override
    public List<Entreprise> getAllEntreprises() {
        return entrepriseRepository.findAll();
    }
}

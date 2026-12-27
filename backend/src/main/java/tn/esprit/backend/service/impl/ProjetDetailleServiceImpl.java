package tn.esprit.backend.service.impl;

import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.backend.entity.Projet;
import tn.esprit.backend.entity.ProjetDetaille;
import tn.esprit.backend.repository.ProjetDetailleRepository;
import tn.esprit.backend.repository.ProjetRepository;
import tn.esprit.backend.service.IProjetDetailleService;

import java.util.List;

@Service
@AllArgsConstructor
public class ProjetDetailleServiceImpl implements IProjetDetailleService {

    ProjetDetailleRepository projetDetailleRepository;
    ProjetRepository projetRepository;

    @Override
    public ProjetDetaille addProjetDetaille(ProjetDetaille projetDetaille) {
        projetDetaille.setId(null);
        projetDetaille.setProjet(resolveProjet(projetDetaille.getProjet()));
        return projetDetailleRepository.save(projetDetaille);
    }

    @Override
    @Transactional
    public ProjetDetaille updateProjetDetaille(ProjetDetaille projetDetaille) {
        ProjetDetaille existing = getProjetDetailleById(projetDetaille.getId());
        existing.setDescription(projetDetaille.getDescription());
        existing.setTechnologie(projetDetaille.getTechnologie());
        existing.setCoutProvisoire(projetDetaille.getCoutProvisoire());
        existing.setDateDebut(projetDetaille.getDateDebut());
        existing.setProjet(resolveProjet(projetDetaille.getProjet()));
        return projetDetailleRepository.save(existing);
    }

    @Override
    public void deleteProjetDetaille(Long id) {
        projetDetailleRepository.delete(getProjetDetailleById(id));
    }

    @Override
    public ProjetDetaille getProjetDetailleById(Long id) {
        if (id == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "id manquant");
        }
        return projetDetailleRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Projet détaillé introuvable : " + id));
    }

    @Override
    public List<ProjetDetaille> getAllProjetsDetailles() {
        return projetDetailleRepository.findAll();
    }

    @Override
    public List<ProjetDetaille> getProjetDetaillesByProjet(Long projetId) {
        return projetDetailleRepository.findByProjetId(projetId);
    }

    @Override
    @Transactional
    public ProjetDetaille assignProjetDetailleToProjet(Long projetDetailleId, Long projetId) {
        ProjetDetaille projetDetaille = getProjetDetailleById(projetDetailleId);
        projetDetaille.setProjet(findProjet(projetId));
        return projetDetailleRepository.save(projetDetaille);
    }

    private Projet resolveProjet(Projet ref) {
        return (ref == null || ref.getId() == null) ? null : findProjet(ref.getId());
    }

    private Projet findProjet(Long id) {
        return projetRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Projet introuvable : " + id));
    }
}

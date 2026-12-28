package tn.esprit.backend.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.backend.entity.Entreprise;
import tn.esprit.backend.entity.Equipe;
import tn.esprit.backend.entity.Projet;
import tn.esprit.backend.repository.EntrepriseRepository;
import tn.esprit.backend.repository.EquipeRepository;
import tn.esprit.backend.repository.ProjetRepository;
import tn.esprit.backend.service.impl.EquipeServiceImpl;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EquipeServiceImplTest {

    @Mock EquipeRepository equipeRepository;
    @Mock EntrepriseRepository entrepriseRepository;
    @Mock ProjetRepository projetRepository;
    @InjectMocks EquipeServiceImpl service;

    @Test
    void updateKeepsExistingProjectAssignments() {
        Projet projet = Projet.builder().id(5L).sujet("CI/CD").build();
        Equipe stored = Equipe.builder().id(1L).nom("Old").specialite("Dev").build();
        stored.getProjets().add(projet);
        when(equipeRepository.findById(1L)).thenReturn(Optional.of(stored));
        when(equipeRepository.save(any(Equipe.class))).thenAnswer(inv -> inv.getArgument(0));

        // The client never sends "projets" (it is @JsonIgnore)
        Equipe fromClient = Equipe.builder().id(1L).nom("New").specialite("DevOps").build();
        Equipe result = service.updateEquipe(fromClient);

        assertThat(result.getNom()).isEqualTo("New");
        assertThat(result.getSpecialite()).isEqualTo("DevOps");
        assertThat(result.getProjets()).containsExactly(projet);
    }

    @Test
    void updateResolvesEntrepriseById() {
        Entreprise entreprise = Entreprise.builder().id(2L).nom("ESPRIT").build();
        when(equipeRepository.findById(1L)).thenReturn(Optional.of(Equipe.builder().id(1L).build()));
        when(entrepriseRepository.findById(2L)).thenReturn(Optional.of(entreprise));
        when(equipeRepository.save(any(Equipe.class))).thenAnswer(inv -> inv.getArgument(0));

        Equipe fromClient = Equipe.builder().id(1L).nom("A").entreprise(Entreprise.builder().id(2L).build()).build();

        assertThat(service.updateEquipe(fromClient).getEntreprise()).isSameAs(entreprise);
    }

    @Test
    void assignToUnknownEquipeReturns404InsteadOfNullPointer() {
        when(equipeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.assignEquipeToProjet(99L, 1L))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("404");
    }

    @Test
    void assignToProjetDoesNotDuplicate() {
        Projet projet = Projet.builder().id(5L).build();
        Equipe equipe = Equipe.builder().id(1L).build();
        when(equipeRepository.findById(1L)).thenReturn(Optional.of(equipe));
        when(projetRepository.findById(5L)).thenReturn(Optional.of(projet));
        when(equipeRepository.save(any(Equipe.class))).thenAnswer(inv -> inv.getArgument(0));

        service.assignEquipeToProjet(1L, 5L);
        service.assignEquipeToProjet(1L, 5L);

        assertThat(equipe.getProjets()).hasSize(1);
    }

    @Test
    void addIgnoresEntrepriseWithoutId() {
        when(equipeRepository.save(any(Equipe.class))).thenAnswer(inv -> inv.getArgument(0));

        Equipe result = service.addEquipe(Equipe.builder().nom("A").entreprise(new Entreprise()).build());

        assertThat(result.getEntreprise()).isNull();
        verifyNoInteractions(entrepriseRepository);
    }
}

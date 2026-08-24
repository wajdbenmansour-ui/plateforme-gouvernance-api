package com.banque.security.controller;

import com.banque.security.dto.CreateRoleRequest;
import com.banque.security.dto.RoleCatalogueDto;
import com.banque.security.exception.BusinessException;
import com.banque.security.model.RoleCatalogue;
import com.banque.security.model.Role;
import com.banque.security.repository.RoleCatalogueRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Catalogue des rôles applicatifs, réservé à l'ADMIN, depuis
 * "Gérer Utilisateurs" (voir SecurityConfig : /api/admin/** -> hasRole(ADMIN)).
 */
@RestController
@RequestMapping("/api/admin/roles")
@RequiredArgsConstructor
public class RoleCatalogueController {

    private final RoleCatalogueRepository repository;

    @GetMapping
    @Transactional
    public ResponseEntity<List<RoleCatalogueDto>> lister() {
        // Tous les rôles du catalogue sont Actifs (comme EXTERNAL_*), y compris ceux
        // créés avant et marqués "catalogue seul".
        List<RoleCatalogue> roles = repository.findAll();
        for (RoleCatalogue r : roles) {
            if (!r.isActifAuthentification()) {
                r.setActifAuthentification(true);
            }
        }
        repository.saveAll(roles);
        return ResponseEntity.ok(roles.stream()
                .map(RoleCatalogueDto::fromEntity)
                .collect(Collectors.toList()));
    }

    /**
     * Ajoute un nouveau rôle dans la base (table `roles`). Le rôle devient
     * immédiatement sélectionnable dans le catalogue et affectable à une
     * API, mais N'EST PAS utilisable pour se connecter tant qu'il n'a pas
     * aussi été ajouté à l'enum Role côté code et redéployé — voir le
     * champ "avertissement" de la réponse.
     */
    @PostMapping
    @Transactional
    public ResponseEntity<Map<String, Object>> ajouter(@Valid @RequestBody CreateRoleRequest request) {
        String code = request.getCode().trim().toUpperCase().replace(' ', '_');
        if (repository.existsByCode(code)) {
            throw new BusinessException("Ce code de rôle existe déjà", HttpStatus.CONFLICT);
        }

        // Comme les rôles externes : immédiatement ACTIF (affectation API + catalogue)
        RoleCatalogue role = RoleCatalogue.builder()
                .code(code)
                .libelle(request.getLibelle())
                .actifAuthentification(true)
                .build();
        RoleCatalogueDto dto = RoleCatalogueDto.fromEntity(repository.save(role));

        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "role", dto,
                "avertissement", ""
        ));
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> supprimer(@PathVariable Long id) {
        if (!repository.existsById(id)) {
            throw new BusinessException("Rôle introuvable", HttpStatus.NOT_FOUND);
        }
        repository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}

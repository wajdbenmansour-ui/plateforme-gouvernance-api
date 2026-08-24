package com.banque.api;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/**
 * Affectation d'un rôle applicatif à une API, depuis "Gérer Utilisateurs".
 * Réservé à l'ADMIN (voir SecurityConfig : /api/admin/** -> hasRole(ADMIN)).
 *
 * Implémentation : le rôle est ajouté/retiré dans Api.tagsExternes avec le
 * préfixe "ROLE:" (voir Api.affecterRole / Api.getRolesAffectes), pour
 * rester cohérent avec la colonne déjà existante plutôt que d'en créer une
 * nouvelle — voir sql/alter_table_api_tags_externes.sql pour le script
 * documentant cet élargissement de colonne.
 */
@RestController
@RequestMapping("/api/admin/apis")
@RequiredArgsConstructor
public class AdminApiRoleController {

    private final ApiRepository apiRepository;

    @PostMapping("/{id}/roles/{roleCode}")
    @Transactional
    public ResponseEntity<ApiDto> affecterRole(@PathVariable Long id, @PathVariable String roleCode) {
        Api api = apiRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "API introuvable"));
        api.affecterRole(roleCode.toUpperCase());
        return ResponseEntity.ok(ApiDto.fromEntity(apiRepository.save(api)));
    }

    @DeleteMapping("/{id}/roles/{roleCode}")
    @Transactional
    public ResponseEntity<ApiDto> retirerRole(@PathVariable Long id, @PathVariable String roleCode) {
        Api api = apiRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "API introuvable"));
        api.retirerRole(roleCode.toUpperCase());
        return ResponseEntity.ok(ApiDto.fromEntity(apiRepository.save(api)));
    }
}

package com.banque.api;

import com.banque.security.service.CurrentUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Catalogue des APIs — lecture seule pour tous les rôles authentifiés,
 * avec des vues scoped par profil. Il n'existe volontairement AUCUN
 * endpoint POST de création d'API ici : la seule façon d'ajouter une
 * API est de la créer/publier dans WSO2, puis de synchroniser
 * (voir Wso2SyncController : POST /api/admin/wso2/synchroniser).
 *
 * Les mutations (revue, publication, dépréciation, retrait) sont
 * protégées par @PreAuthorize en plus des règles HTTP de SecurityConfig.
 */
@RestController
@RequestMapping("/api/apis")
@RequiredArgsConstructor
public class ApiController {

    private final ApiGovernanceService service;
    private final CurrentUserService currentUserService;

    /** Recherche générale (ADMIN / USER_SECURITY / USER_BA), avec filtres optionnels */
    @GetMapping
    public ResponseEntity<List<ApiDto>> rechercher(
            @RequestParam(required = false) String nom,
            @RequestParam(required = false) ApiStatutGouvernance statutGouvernance,
            @RequestParam(required = false) ApiStatutWso2 statutWso2) {
        return ResponseEntity.ok(service.rechercher(nom, statutGouvernance, statutWso2));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiDto> obtenir(@PathVariable Long id) {
        return ResponseEntity.ok(service.obtenir(id));
    }

    /**
     * Contenu du fichier Swagger d'une API, récupéré côté serveur (le
     * backend détient le token WSO2, jamais exposé au navigateur).
     * Accessible à tout profil authentifié — ADMIN, USER_SECURITY,
     * USER_BA, et utilisateurs externes pour leurs propres APIs.
     */
    @GetMapping(value = "/{id}/swagger", produces = "application/json")
    public ResponseEntity<String> obtenirSwagger(@PathVariable Long id) {
        return ResponseEntity.ok(service.obtenirSwagger(id));
    }

    /** Catalogue publié, pour l'espace USER_BA */
    @GetMapping("/catalogue-ba")
    public ResponseEntity<List<ApiDto>> catalogueBa(@RequestParam(required = false) String nom) {
        return ResponseEntity.ok(service.catalogueBa(nom));
    }

    /** File d'attente de revue, pour l'espace USER_SECURITY */
    @GetMapping("/revue-securite")
    public ResponseEntity<List<ApiDto>> fileRevueSecurite(@RequestParam(required = false) String nom) {
        return ResponseEntity.ok(service.fileRevueSecurite(nom));
    }

    /** ADMIN : envoyer une API importée de WSO2 en revue sécurité */
    @PostMapping("/{id}/envoyer-revue")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiDto> envoyerEnRevue(@PathVariable Long id) {
        return ResponseEntity.ok(service.envoyerEnRevueSecurite(id));
    }

    /** USER_SECURITY (ou ADMIN) : approuver ou rejeter */
    @PatchMapping("/{id}/revue-securite")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER_SECURITY')")
    public ResponseEntity<ApiDto> traiterRevue(@PathVariable Long id,
                                                @RequestBody RevueSecuriteRequest decision,
                                                Authentication authentication) {
        return ResponseEntity.ok(service.traiterRevueSecurite(id, decision, currentUserService.nomComplet(authentication)));
    }

    /** ADMIN : publier une API approuvée */
    @PostMapping("/{id}/publier")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiDto> publier(@PathVariable Long id) {
        return ResponseEntity.ok(service.publier(id));
    }

    @PostMapping("/{id}/deprecier")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiDto> deprecier(@PathVariable Long id) {
        return ResponseEntity.ok(service.deprecier(id));
    }

    @PostMapping("/{id}/retirer")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiDto> retirer(@PathVariable Long id) {
        return ResponseEntity.ok(service.retirer(id));
    }

    // NB : il n'existe plus d'endpoint "visibilite-externe" à part —
    // la visibilité externe EST l'affectation de rôle (voir
    // AdminApiRoleController : POST/DELETE /api/admin/apis/{id}/roles/{roleCode}),
    // seul mécanisme qui modifie Api.tagsExternes désormais.
}
package com.banque.api;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Catalogue d'APIs scoped pour les utilisateurs externes. Chaque système
 * externe (myBIAT, SAP, T24 — trois systèmes distincts) ne voit QUE les
 * APIs publiées et explicitement affectées à son rôle (EXTERNAL_MYBIAT,
 * EXTERNAL_SAP, EXTERNAL_T24 — voir "Gérer Utilisateurs > Affectation de
 * rôle par API"), jamais le catalogue complet. C'est EXACTEMENT le même
 * champ que la colonne "Visibilité externe" affichée partout ailleurs
 * (Api.tagsExternes, tag préfixé "ROLE:"). Filtre optionnel par nom.
 */
@RestController
@RequiredArgsConstructor
public class ExternalApiController {

    private final ApiGovernanceService service;

    @GetMapping("/api/external/mybiat/apis")
    public ResponseEntity<List<ApiDto>> catalogueMyBiat(@RequestParam(required = false) String nom) {
        return ResponseEntity.ok(service.catalogueExterne("EXTERNAL_MYBIAT", nom));
    }

    @GetMapping("/api/external/sap/apis")
    public ResponseEntity<List<ApiDto>> catalogueSap(@RequestParam(required = false) String nom) {
        return ResponseEntity.ok(service.catalogueExterne("EXTERNAL_SAP", nom));
    }

    @GetMapping("/api/external/t24/apis")
    public ResponseEntity<List<ApiDto>> catalogueT24(@RequestParam(required = false) String nom) {
        return ResponseEntity.ok(service.catalogueExterne("EXTERNAL_T24", nom));
    }
}

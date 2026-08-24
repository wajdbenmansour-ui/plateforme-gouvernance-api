package com.banque.security.controller;

import com.banque.security.dto.UserDto;
import com.banque.security.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints "racine" de chaque espace, un par profil, pour valider le
 * cloisonnement RBAC défini dans SecurityConfig. Chaque dashboard
 * frontend (Admin, Security, BA, myBIAT, SAP T24) appelle son propre
 * endpoint /me au chargement pour récupérer les infos de session.
 */
@RestController
@RequiredArgsConstructor
public class ProfileController {

    private final UserRepository userRepository;

    /** Commun à tous les profils authentifiés : infos de l'utilisateur courant */
    @GetMapping("/api/auth/me")
    public ResponseEntity<UserDto> monProfil(Authentication authentication) {
        return ResponseEntity.ok(
                userRepository.findByUsername(authentication.getName())
                        .map(UserDto::fromEntity)
                        .orElseThrow()
        );
    }

    @GetMapping("/api/security/accueil")
    public ResponseEntity<String> accueilSecurity() {
        return ResponseEntity.ok("Espace USER_SECURITY : revue et validation des APIs / Swagger");
    }

    @GetMapping("/api/ba/accueil")
    public ResponseEntity<String> accueilBa() {
        return ResponseEntity.ok("Espace USER_BA : catalogue des APIs publiées");
    }

    @GetMapping("/api/external/mybiat/accueil")
    public ResponseEntity<String> accueilMyBiat() {
        return ResponseEntity.ok("Espace externe myBIAT");
    }

    @GetMapping("/api/external/sap/accueil")
    public ResponseEntity<String> accueilSap() {
        return ResponseEntity.ok("Espace externe SAP");
    }

    @GetMapping("/api/external/t24/accueil")
    public ResponseEntity<String> accueilT24() {
        return ResponseEntity.ok("Espace externe T24");
    }
}

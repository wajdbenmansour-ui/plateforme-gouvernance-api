package com.banque.security.controller;

import com.banque.security.dto.ApprovalDecisionRequest;
import com.banque.security.dto.CreateInternalUserRequest;
import com.banque.security.dto.UserDto;
import com.banque.security.model.Role;
import com.banque.security.model.UserStatus;
import com.banque.security.service.CurrentUserService;
import com.banque.security.service.UserManagementService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Réservé au rôle ADMIN (voir SecurityConfig : /api/admin/** -> hasRole(ADMIN)).
 * Couvre la table de gestion des utilisateurs demandée : liste complète,
 * création de comptes internes, et workflow d'autorisation des comptes
 * externes myBIAT / SAP / T24.
 */
@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class UserManagementController {

    private final UserManagementService userManagementService;
    private final CurrentUserService currentUserService;

    /** Liste complète des utilisateurs (table utilisateurs en base) */
    @GetMapping
    public ResponseEntity<List<UserDto>> listerTous() {
        return ResponseEntity.ok(userManagementService.listerTousLesUtilisateurs());
    }

    /** Demandes externes (myBIAT / SAP / T24) en attente d'approbation */
    @GetMapping("/externes/en-attente")
    public ResponseEntity<List<UserDto>> listerDemandesExternesEnAttente() {
        return ResponseEntity.ok(userManagementService.listerUtilisateursExternesEnAttente());
    }

    /** Tous les utilisateurs externes, tous statuts confondus */
    @GetMapping("/externes")
    public ResponseEntity<List<UserDto>> listerUtilisateursExternes() {
        return ResponseEntity.ok(userManagementService.listerUtilisateursExternes());
    }

    /** Création d'un compte interne : ADMIN, USER_SECURITY ou USER_BA */
    @PostMapping("/internes")
    public ResponseEntity<UserDto> creerUtilisateurInterne(@Valid @RequestBody CreateInternalUserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(userManagementService.creerUtilisateurInterne(request));
    }

    /** Approbation ou rejet d'une demande d'accès externe */
    @PatchMapping("/{id}/approbation")
    public ResponseEntity<UserDto> traiterApprobation(@PathVariable Long id,
                                                       @Valid @RequestBody ApprovalDecisionRequest decision,
                                                       Authentication authentication) {
        String traitePar = currentUserService.nomComplet(authentication);
        return ResponseEntity.ok(userManagementService.traiterApprobationExterne(id, decision, traitePar));
    }

    /**
     * Affectation / changement de rôle par l'ADMIN (ex. après une demande
     * externe, ou correction manuelle). Body query : ?role=EXTERNAL_SAP
     */
    @PatchMapping("/{id}/role")
    public ResponseEntity<UserDto> changerRole(@PathVariable Long id, @RequestParam Role role) {
        return ResponseEntity.ok(userManagementService.changerRole(id, role));
    }

    /** Changement manuel de statut (désactivation, réactivation, déverrouillage...) */
    @PatchMapping("/{id}/statut")
    public ResponseEntity<UserDto> changerStatut(@PathVariable Long id, @RequestParam UserStatus statut) {
        return ResponseEntity.ok(userManagementService.changerStatut(id, statut));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable Long id) {
        userManagementService.supprimerUtilisateur(id);
        return ResponseEntity.noContent().build();
    }
}

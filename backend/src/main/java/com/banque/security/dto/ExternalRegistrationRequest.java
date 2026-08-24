package com.banque.security.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * Auto-inscription d'un utilisateur externe.
 * Aucun choix de système / rôle côté demandeur : le rôle (EXTERNAL_MYBIAT,
 * EXTERNAL_SAP ou EXTERNAL_T24) est affecté exclusivement par l'ADMIN
 * lors de l'approbation de la demande.
 * Le compte reste EN_ATTENTE_APPROBATION jusqu'à validation admin.
 */
@Getter
@Setter
public class ExternalRegistrationRequest {

    @NotBlank
    @Size(min = 4, max = 50)
    private String username;

    @NotBlank
    @Size(min = 8, message = "Le mot de passe doit contenir au moins 8 caractères")
    private String password;

    @NotBlank
    @Email
    private String email;

    @NotBlank
    private String nom;

    @NotBlank
    private String prenom;

    @NotBlank
    @Size(max = 500)
    private String motifDemande;
}

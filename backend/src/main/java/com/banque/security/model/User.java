package com.banque.security.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Entité principale de gestion des utilisateurs, persistée dans la table
 * `utilisateurs`. Couvre à la fois les utilisateurs internes (ADMIN,
 * USER_SECURITY, USER_BA) et externes (myBIAT, SAP T24).
 */
@Entity
@Table(name = "utilisateurs", uniqueConstraints = {
        @UniqueConstraint(columnNames = "username"),
        @UniqueConstraint(columnNames = "email")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String username;

    @Column(nullable = false)
    private String password; // stocké encodé en BCrypt

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(nullable = false, length = 100)
    private String nom;

    @Column(nullable = false, length = 100)
    private String prenom;

    /**
     * Rôle applicatif. Peut être null uniquement pour une demande externe
     * encore EN_ATTENTE_APPROBATION : l'ADMIN l'affecte à l'approbation.
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = true, length = 30)
    private Role role;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private UserStatus statut = UserStatus.ACTIF;

    /** true si l'utilisateur appartient à un système externe (myBIAT / SAP T24) */
    @Column(nullable = false)
    @Builder.Default
    private boolean externe = false;

    /** Nom du système d'origine pour un utilisateur externe, ex : "MYBIAT", "SAP", "T24" */
    @Column(name = "systeme_origine", length = 50)
    private String systemeOrigine;

    /** Justification / motif de la demande d'accès (utilisateurs externes) */
    @Column(name = "motif_demande", length = 500)
    private String motifDemande;

    @Column(name = "date_creation", nullable = false, updatable = false)
    private LocalDateTime dateCreation;

    @Column(name = "date_approbation")
    private LocalDateTime dateApprobation;

    @Column(name = "approuve_par", length = 100)
    private String approuvePar;

    @Column(name = "motif_rejet", length = 500)
    private String motifRejet;

    @Column(name = "derniere_connexion")
    private LocalDateTime derniereConnexion;

    @Column(name = "tentatives_echouees", nullable = false)
    @Builder.Default
    private int tentativesEchouees = 0;

    @PrePersist
    protected void onCreate() {
        this.dateCreation = LocalDateTime.now();
        if (this.statut == null) {
            this.statut = this.externe ? UserStatus.EN_ATTENTE_APPROBATION : UserStatus.ACTIF;
        }
    }
}

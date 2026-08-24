package com.banque.security.model;

import jakarta.persistence.*;
import lombok.*;

/**
 * Table `roles` en base, reflet des rôles applicatifs disponibles.
 *
 * IMPORTANT (cadrage explicite du projet) : il n'existe PAS de mécanisme
 * de rôle 100% dynamique côté Spring Security — l'enum {@link Role} reste
 * la source de vérité pour l'authentification/RBAC. Cette table sert de
 * CATALOGUE consultable/enrichissable depuis "Gérer Utilisateurs" (ex :
 * pour affecter un rôle à une API, voir AdminApiRoleController) ; ajouter
 * une ligne ici la rend visible et sélectionnable dans l'UI, mais un
 * NOUVEAU rôle n'est utilisable pour la connexion qu'après avoir aussi
 * été ajouté à l'enum Role et redéployé (voir le message renvoyé par
 * POST /api/admin/roles).
 */
@Entity
@Table(name = "roles")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoleCatalogue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String code;

    @Column(nullable = false, length = 150)
    private String libelle;

    /** true si ce rôle existe aussi dans l'enum Role (donc utilisable pour se connecter) */
    @Column(name = "actif_authentification", nullable = false)
    @Builder.Default
    private boolean actifAuthentification = false;
}

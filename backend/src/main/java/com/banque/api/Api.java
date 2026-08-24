package com.banque.api;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Miroir LOCAL, en lecture seule du point de vue métier, des APIs
 * définies dans WSO2 API Manager.
 *
 * IMPORTANT : cette table n'est JAMAIS alimentée par une création
 * manuelle depuis la plateforme. La seule source de vérité pour la
 * définition d'une API est WSO2 ; {@link com.banque.wso2.Wso2SyncService}
 * synchronise périodiquement (et à la demande) le contenu de cette table
 * à partir de l'API Publisher REST v4 de WSO2 (GET /apis).
 *
 * La plateforme ajoute uniquement une couche de gouvernance par-dessus
 * (statutGouvernance, revue sécurité, checklist Swagger, visibilité
 * externe) sans jamais modifier la définition de l'API elle-même côté WSO2.
 */
@Entity
@Table(name = "apis")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Api {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identifiant WSO2 (UUID de l'API dans le Publisher) — clé de rapprochement */
    @Column(name = "wso2_id", nullable = false, unique = true, length = 100)
    private String wso2Id;

    @Column(nullable = false, length = 200)
    private String nom;

    @Column(nullable = false, length = 30)
    private String version;

    @Column(length = 200)
    private String contexte;

    @Column(length = 100)
    private String fournisseur;

    @Column(length = 1000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut_wso2", length = 30)
    private ApiStatutWso2 statutWso2;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut_gouvernance", nullable = false, length = 40)
    @Builder.Default
    private ApiStatutGouvernance statutGouvernance = ApiStatutGouvernance.CREEE;

    @Column(name = "url_swagger", length = 500)
    private String urlSwagger;

    @Column(name = "url_endpoint", length = 500)
    private String urlEndpoint;

    /**
     * Colonne unique regroupant DEUX types de tags séparés par virgule, pour
     * rester cohérent avec le modèle existant (une seule colonne de
     * visibilité/affectation plutôt que d'en multiplier) :
     *  - tags "système externe"  : valeur brute, ex "MYBIAT", "SAP", "T24"
     *  - tags "rôle affecté"     : préfixés "ROLE:", ex "ROLE:USER_BA"
     * Exemple de contenu : "SAP,MYBIAT,ROLE:USER_BA,ROLE:USER_SECURITY".
     * Voir Gérer Utilisateurs > affectation de rôle par API, et le script
     * sql/alter_table_api_tags_externes.sql qui documente/élargit cette
     * colonne pour accueillir les deux usages.
     */
    @Column(name = "tags_externes", length = 500)
    private String tagsExternes;

    @Column(name = "date_synchronisation", nullable = false)
    private LocalDateTime dateSynchronisation;

    @Column(name = "date_revue_securite")
    private LocalDateTime dateRevueSecurite;

    @Column(name = "revue_par", length = 100)
    private String revuePar;

    @Column(name = "motif_rejet_securite", length = 500)
    private String motifRejetSecurite;

    /**
     * Ressources exposées par l'API (méthode HTTP + chemin + politique de
     * throttling par opération), importées telles quelles depuis le détail
     * WSO2 de l'API (GET /apis/{id}). Utile pour l'ADMIN qui a besoin de
     * voir toutes les informations (ressources, méthodes, policies...).
     */
    @ElementCollection
    @CollectionTable(name = "api_resources", joinColumns = @JoinColumn(name = "api_id"))
    @Builder.Default
    private List<ApiResource> resources = new java.util.ArrayList<>();

    /** Politiques de souscription/throttling définies au niveau de l'API (ex : Gold, Silver, Bronze) */
    @ElementCollection
    @CollectionTable(name = "api_policies", joinColumns = @JoinColumn(name = "api_id"))
    @Column(name = "politique")
    @Builder.Default
    private List<String> politiques = new java.util.ArrayList<>();

    /** Méthode d'authentification métier de l'API (api_key, oauth2, basic, token, ...), extraite de WSO2 — jamais saisie manuellement. */
    @Column(name = "security_auth_type", length = 50)
    private String securityAuthType;
    /** Web Application Firewall activé pour cette API (checked/non-checked), modifiable par ADMIN/USER_SECURITY */
    @Column(name = "waf", nullable = false)
    @Builder.Default
    private boolean waf = false;

    /** Politiques de médiation appliquées sur le flux de requête (in-flow), importées de WSO2 */
    @ElementCollection
    @CollectionTable(name = "api_policies_request", joinColumns = @JoinColumn(name = "api_id"))
    @Column(name = "politique")
    @Builder.Default
    private List<String> politiquesRequest = new java.util.ArrayList<>();

    /** Politiques de médiation appliquées sur le flux de réponse (out-flow), importées de WSO2 */
    @ElementCollection
    @CollectionTable(name = "api_policies_response", joinColumns = @JoinColumn(name = "api_id"))
    @Column(name = "politique")
    @Builder.Default
    private List<String> politiquesResponse = new java.util.ArrayList<>();

    /** Politiques de médiation appliquées sur le flux d'erreur (fault-flow), importées de WSO2 */
    @ElementCollection
    @CollectionTable(name = "api_policies_fault", joinColumns = @JoinColumn(name = "api_id"))
    @Column(name = "politique")
    @Builder.Default
    private List<String> politiquesFault = new java.util.ArrayList<>();

    private static final String PREFIXE_ROLE = "ROLE:";

    private List<String> tousLesTags() {
        if (tagsExternes == null || tagsExternes.isBlank()) {
            return List.of();
        }
        return Arrays.stream(tagsExternes.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
    }

    /** Uniquement les tags "système externe" (MYBIAT, SAP, T24...), les tags "ROLE:" en sont exclus */
    public List<String> getListeTagsExternes() {
        return tousLesTags().stream()
                .filter(t -> !t.startsWith(PREFIXE_ROLE))
                .collect(Collectors.toList());
    }

    /** Rôles affectés à cette API (préfixe "ROLE:" retiré), ex : ["USER_BA", "USER_SECURITY"] */
    public List<String> getRolesAffectes() {
        return tousLesTags().stream()
                .filter(t -> t.startsWith(PREFIXE_ROLE))
                .map(t -> t.substring(PREFIXE_ROLE.length()))
                .collect(Collectors.toList());
    }

    /**
     * true si cette API est visible pour ce système externe/rôle (ex :
     * "EXTERNAL_SAP") — c'est-à-dire si le rôle correspondant lui a été
     * affecté (voir affecterRole). C'est le même mécanisme, unique, que
     * la colonne "Visibilité externe" affichée dans toute l'application.
     */
    public boolean estVisiblePourSysteme(String roleCode) {
        return getRolesAffectes().contains(roleCode);
    }

    /** Ajoute un rôle (sans doublon) tout en conservant les tags système externe existants */
    public void affecterRole(String roleCode) {
        java.util.LinkedHashSet<String> tags = new java.util.LinkedHashSet<>(tousLesTags());
        tags.add(PREFIXE_ROLE + roleCode);
        this.tagsExternes = String.join(",", tags);
    }

    /** Retire un rôle précédemment affecté, sans toucher aux autres tags */
    public void retirerRole(String roleCode) {
        java.util.LinkedHashSet<String> tags = new java.util.LinkedHashSet<>(tousLesTags());
        tags.remove(PREFIXE_ROLE + roleCode);
        this.tagsExternes = String.join(",", tags);
    }
}

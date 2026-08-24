package com.banque.wso2;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * Représentation simplifiée d'une API telle que renvoyée par
 * l'API Publisher REST v4 de WSO2 (GET /api/am/publisher/v4/apis pour le
 * résumé, GET /api/am/publisher/v4/apis/{id} pour resources/policies).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Wso2ApiSummary {
    private String id;              // UUID WSO2
    private String name;
    private String version;
    private String context;
    private String provider;
    private String description;
    private String lifeCycleStatus; // CREATED, PUBLISHED, DEPRECATED, RETIRED, BLOCKED, PROTOTYPED
    private String swaggerUrl;
    private String endpointUrl;

    /** Ressources (méthode HTTP + chemin + policy), issues du détail complet WSO2 */
    @Builder.Default
    private List<Wso2Resource> resources = List.of();

    /** Policies de souscription au niveau de l'API (ex : Gold, Silver, Bronze) */
    @Builder.Default
    private List<String> policies = List.of();

    /**
     * Policies de médiation par flux ("operation policies" WSO2),
     * agrégées sur toutes les opérations de l'API pour la colonne
     * "Operation Policies" (ADMIN uniquement côté UI).
     */
    @Builder.Default
    private List<String> policiesRequest = List.of();
    @Builder.Default
    private List<String> policiesResponse = List.of();
    @Builder.Default
    private List<String> policiesFault = List.of();

    /**
     * Méthode(s) d'authentification de l'API telle(s) que déclarée(s) dans
     * WSO2 (champ "securitySchemes" du détail Publisher), ex : "oauth2",
     * "api_key", "basic_auth". Plusieurs valeurs possibles -> jointes par
     * virgule. Alimente Api.securityAuthType, qui n'est donc JAMAIS saisi
     * manuellement : il vient toujours de l'API elle-même.
     */
    private String securityAuthType;
}

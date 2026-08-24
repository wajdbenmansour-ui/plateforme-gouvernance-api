package com.banque.wso2;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Propriétés d'intégration WSO2 API Manager (Publisher REST v4).
 *
 * wso2.enabled=true  -> appels réels vers WSO2 (base-url + credentials).
 * wso2.enabled=false -> mode simulation locale (données factices, aucun appel réseau).
 *
 * Authentification (recommandé pour le Publisher) :
 *  1. Dynamic Client Registration (DCR) si client-id / client-secret absents
 *  2. OAuth2 password grant avec le compte publisher (admin)
 *     — plus fiable que client_credentials pour lister toutes les APIs.
 */
@Component
@ConfigurationProperties(prefix = "wso2")
@Getter
@Setter
public class Wso2Properties {
    /** true = appels réels WSO2 Publisher ; false = simulation locale */
    private boolean enabled = true;

    /** URL de base WSO2 (ex. https://localhost:9443) — sans slash final */
    private String baseUrl = "https://localhost:9443";

    private String publisherUsername = "admin";
    private String publisherPassword = "admin";

    /**
     * Client OAuth2 optionnel (si fournis, le DCR est sauté).
     * Sinon : enregistrement dynamique via /client-registration/v0.17/register
     */
    private String clientId;
    private String clientSecret;

    /**
     * Type de grant OAuth2 : "password" (défaut, recommandé) ou "client_credentials".
     */
    private String grantType = "password";

    /** Scopes Publisher nécessaires pour lister / lire les APIs */
    private String scopes = "apim:api_view apim:api_create apim:api_publish apim:api_delete apim:subscribe apim:tier_view apim:api_product_import_export";

    /** Chemin DCR (version selon votre APIM, souvent v0.17) */
    private String dcrPath = "/client-registration/v0.17/register";

    private String syncCron = "0 */15 * * * *";
    private boolean trustAllCerts = true;
}

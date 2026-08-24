package com.banque.wso2;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Client d'accès à l'API Publisher REST v4 de WSO2 API Manager.
 * C'est l'UNIQUE point d'entrée des définitions d'API dans la plateforme :
 * aucune API n'est jamais créée depuis notre back-office, seulement
 * importée (GET) depuis WSO2 puis reflétée localement par Wso2SyncService.
 *
 * Deux niveaux d'appel côté WSO2 :
 *  - GET /apis          -> résumé (nom, version, contexte, statut...)
 *  - GET /apis/{id}     -> détail complet (resources/operations, policies)
 *
 * listerApis() combine les deux : un résumé par API, enrichi de ses
 * ressources et policies, pour donner à l'ADMIN une vue complète
 * (ressources, méthodes, policies...) sans appel supplémentaire côté UI.
 *
 * En mode simulation (wso2.enabled=false), renvoie un jeu de données de
 * démonstration fixe (avec ressources/policies), pour développer/tester
 * sans instance WSO2.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class Wso2Client {

    private final Wso2Properties properties;
    private final Wso2TokenService tokenService;
    private final WebClient.Builder webClientBuilder;

    public boolean isEnabled() {
        return properties.isEnabled();
    }

    /** Equivalent d'un GET Postman sur /api/am/publisher/v4/apis, enrichi du détail de chaque API */
    public Mono<List<Wso2ApiSummary>> listerApis() {
        if (!properties.isEnabled()) {
            log.warn("wso2.enabled=false : retour du jeu de données de simulation (aucun appel WSO2 réel)");
            return Mono.just(donneesSimulation());
        }

        return tokenService.obtenirToken().flatMap(token ->
                client().get()
                        .uri("/api/am/publisher/v4/apis")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .retrieve()
                        .bodyToMono(new ParameterizedTypeReference<Map<String, Object>>() {})
                        .map(this::mapperReponseListe)
                        .flatMap(resumes -> Flux.fromIterable(resumes)
                                .flatMap(resume -> obtenirDetail(token, resume.getId())
                                        .map(detail -> fusionner(resume, detail))
                                        .defaultIfEmpty(resume))
                                .collectList())
        );
    }

    /** GET /apis/{id} : récupère resources (operations) + policies pour une API */
    private Mono<Wso2ApiSummary> obtenirDetail(String token, String apiId) {
        return client().get()
                .uri("/api/am/publisher/v4/apis/" + apiId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<Map<String, Object>>() {})
                .map(this::mapperDetail)
                .onErrorResume(e -> {
                    log.warn("Impossible de récupérer le détail (resources/policies) de l'API {} : {}", apiId, e.getMessage());
                    return Mono.empty();
                });
    }

    @SuppressWarnings("unchecked")
    private List<Wso2ApiSummary> mapperReponseListe(Map<String, Object> reponse) {
        List<Map<String, Object>> liste = (List<Map<String, Object>>) reponse.getOrDefault("list", List.of());
        return liste.stream().map(item -> Wso2ApiSummary.builder()
                .id((String) item.get("id"))
                .name((String) item.get("name"))
                .version((String) item.get("version"))
                .context((String) item.get("context"))
                .provider((String) item.get("provider"))
                .description((String) item.get("description"))
                .lifeCycleStatus((String) item.get("lifeCycleStatus"))
                .swaggerUrl(buildSwaggerUrl((String) item.get("id")))
                .endpointUrl((String) item.get("context"))
                .build()
        ).collect(Collectors.toList());
    }

    @SuppressWarnings("unchecked")
    private Wso2ApiSummary mapperDetail(Map<String, Object> detail) {
        List<Map<String, Object>> operations = (List<Map<String, Object>>) detail.getOrDefault("operations", List.of());
        List<Wso2Resource> resources = operations.stream()
                .map(op -> Wso2Resource.builder()
                        .methodeHttp((String) op.get("verb"))
                        .chemin((String) op.get("target"))
                        .politiqueThrottling((String) op.get("throttlingPolicy"))
                        .build())
                .collect(Collectors.toList());

        List<String> policies = (List<String>) detail.getOrDefault("policies", List.of());

        // "securityScheme" WSO2 (détail Publisher) : liste des méthodes
        // d'authentification déclarées sur l'API elle-même (ex: ["oauth2",
        // "api_key"], parfois "basic_auth", "oauth_basic_auth_api_key_mandatory"...).
        // Normalisée ici en valeurs métier courtes (api_key, oauth2, basic, token).
        String securityAuthType = extraireSecurityAuthType(detail.get("securityScheme"));

        // "operationPolicies" WSO2 : { request: [...], response: [...], fault: [...] } par opération.
        // Agrégées (noms distincts) sur toutes les opérations de l'API pour la colonne "Operation Policies".
        Set<String> policiesRequest = new LinkedHashSet<>();
        Set<String> policiesResponse = new LinkedHashSet<>();
        Set<String> policiesFault = new LinkedHashSet<>();

        for (Map<String, Object> op : operations) {
            Map<String, Object> operationPolicies = (Map<String, Object>) op.getOrDefault("operationPolicies", Map.of());
            policiesRequest.addAll(extraireNomsPolicies(operationPolicies.get("request")));
            policiesResponse.addAll(extraireNomsPolicies(operationPolicies.get("response")));
            policiesFault.addAll(extraireNomsPolicies(operationPolicies.get("fault")));
        }

        return Wso2ApiSummary.builder()
                .resources(resources)
                .policies(policies)
                .policiesRequest(new ArrayList<>(policiesRequest))
                .policiesResponse(new ArrayList<>(policiesResponse))
                .policiesFault(new ArrayList<>(policiesFault))
                .securityAuthType(securityAuthType)
                .build();
    }

    @SuppressWarnings("unchecked")
    private String extraireSecurityAuthType(Object valeur) {
        if (!(valeur instanceof List)) {
            return null;
        }
        List<String> schemas = (List<String>) valeur;
        Set<String> normalises = new LinkedHashSet<>();
        for (String schema : schemas) {
            if (schema == null) continue;
            String s = schema.toLowerCase();
            if (s.contains("api_key") || s.contains("apikey")) {
                normalises.add("api_key");
            } else if (s.contains("oauth")) {
                normalises.add("oauth2");
            } else if (s.contains("basic")) {
                normalises.add("basic");
            } else if (s.contains("token") || s.contains("jwt")) {
                normalises.add("token");
            } else if (!s.isBlank()) {
                normalises.add(s);
            }
        }
        return normalises.isEmpty() ? null : String.join(",", normalises);
    }

    @SuppressWarnings("unchecked")
    private List<String> extraireNomsPolicies(Object valeur) {
        if (!(valeur instanceof List)) {
            return List.of();
        }
        List<Map<String, Object>> liste = (List<Map<String, Object>>) valeur;
        return liste.stream()
                .map(p -> (String) p.get("policyName"))
                .filter(n -> n != null)
                .collect(Collectors.toList());
    }

    /** Ne conserve que resources/policies du détail, le reste vient déjà du résumé */
    private Wso2ApiSummary fusionner(Wso2ApiSummary resume, Wso2ApiSummary detail) {
        resume.setResources(detail.getResources());
        resume.setPolicies(detail.getPolicies());
        resume.setPoliciesRequest(detail.getPoliciesRequest());
        resume.setPoliciesResponse(detail.getPoliciesResponse());
        resume.setPoliciesFault(detail.getPoliciesFault());
        resume.setSecurityAuthType(detail.getSecurityAuthType());
        return resume;
    }

    /**
     * Récupère le CONTENU du fichier Swagger d'une API (et non une simple
     * URL). C'est volontaire : l'URL Publisher WSO2 brute
     * (/apis/{id}/swagger) exige le token OAuth2 de WSO2 en en-tête, que
     * le navigateur de l'utilisateur n'a évidemment pas — l'ouvrir
     * directement dans un onglet renvoie donc 401 Unauthenticated.
     * En passant par le backend (qui, lui, détient ce token), le
     * frontend peut afficher le contenu sans jamais voir ce token.
     */
    public Mono<String> obtenirSwagger(String wso2Id) {
        if (!properties.isEnabled()) {
            return Mono.just(swaggerSimulation(wso2Id));
        }
        return tokenService.obtenirToken().flatMap(token ->
                client().get()
                        .uri("/api/am/publisher/v4/apis/" + wso2Id + "/swagger")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .retrieve()
                        .bodyToMono(String.class)
        );
    }

    private String swaggerSimulation(String wso2Id) {
        return "{\n  \"openapi\": \"3.0.0\",\n  \"info\": { \"title\": \"API simulée " + wso2Id + "\", \"version\": \"1.0.0\" },\n  \"paths\": {}\n}\n";
    }

    private String buildSwaggerUrl(String apiId) {
        return properties.getBaseUrl() + "/api/am/publisher/v4/apis/" + apiId + "/swagger";
    }

    private WebClient client() {
        return webClientBuilder.baseUrl(properties.getBaseUrl()).build();
    }

    /** Jeu de données factice utilisé en mode simulation local (wso2.enabled=false) */
    private List<Wso2ApiSummary> donneesSimulation() {
        return List.of(
                Wso2ApiSummary.builder()
                        .id("sim-0001").name("API-Virements-SEPA").version("v1")
                        .context("/virements/v1").provider("admin")
                        .description("API de virements interbancaires SEPA")
                        .lifeCycleStatus("PUBLISHED")
                        .resources(List.of(
                                Wso2Resource.builder().methodeHttp("POST").chemin("/virements").politiqueThrottling("Gold").build(),
                                Wso2Resource.builder().methodeHttp("GET").chemin("/virements/{id}").politiqueThrottling("Unlimited").build(),
                                Wso2Resource.builder().methodeHttp("GET").chemin("/virements/{id}/statut").politiqueThrottling("Unlimited").build()
                        ))
                        .policies(List.of("Gold", "Silver", "Unlimited"))
                        .policiesRequest(List.of("Validate JSON Schema", "CORS Request Handler"))
                        .policiesResponse(List.of("Log Response Payload"))
                        .policiesFault(List.of("Custom Error Handler"))
                        .securityAuthType("oauth2")
                        .build(),
                Wso2ApiSummary.builder()
                        .id("sim-0002").name("API-Consultation-Comptes").version("v2")
                        .context("/comptes/v2").provider("admin")
                        .description("Consultation du solde et des mouvements de compte")
                        .lifeCycleStatus("CREATED")
                        .resources(List.of(
                                Wso2Resource.builder().methodeHttp("GET").chemin("/comptes/{id}/solde").politiqueThrottling("Silver").build(),
                                Wso2Resource.builder().methodeHttp("GET").chemin("/comptes/{id}/mouvements").politiqueThrottling("Silver").build()
                        ))
                        .policies(List.of("Silver", "Bronze"))
                        .policiesRequest(List.of("Rate Limiting"))
                        .policiesResponse(List.of("Mask Sensitive Data"))
                        .policiesFault(List.of())
                        .securityAuthType("api_key")
                        .build(),
                Wso2ApiSummary.builder()
                        .id("sim-0003").name("API-MyBIAT-Notifications").version("v1")
                        .context("/mybiat/notifications/v1").provider("admin")
                        .description("Notifications push consommées par myBIAT")
                        .lifeCycleStatus("PUBLISHED")
                        .resources(List.of(
                                Wso2Resource.builder().methodeHttp("POST").chemin("/notifications").politiqueThrottling("Unlimited").build(),
                                Wso2Resource.builder().methodeHttp("GET").chemin("/notifications/{id}").politiqueThrottling("Unlimited").build()
                        ))
                        .policies(List.of("Unlimited"))
                        .policiesRequest(List.of("CORS Request Handler"))
                        .policiesResponse(List.of())
                        .policiesFault(List.of("Custom Error Handler"))
                        .securityAuthType("token")
                        .build(),
                Wso2ApiSummary.builder()
                        .id("sim-0004").name("API-SAP-Comptabilite").version("v1")
                        .context("/sap/comptabilite/v1").provider("admin")
                        .description("Interface comptable exposée à SAP")
                        .lifeCycleStatus("PUBLISHED")
                        .resources(List.of(
                                Wso2Resource.builder().methodeHttp("GET").chemin("/comptabilite/ecritures").politiqueThrottling("Gold").build(),
                                Wso2Resource.builder().methodeHttp("POST").chemin("/comptabilite/ecritures").politiqueThrottling("Gold").build()
                        ))
                        .policies(List.of("Gold"))
                        .policiesRequest(List.of("Validate JSON Schema", "IP Whitelist"))
                        .policiesResponse(List.of("Log Response Payload"))
                        .policiesFault(List.of("Custom Error Handler"))
                        .securityAuthType("basic")
                        .build(),
                Wso2ApiSummary.builder()
                        .id("sim-0005").name("API-T24-Referentiel-Clients").version("v1")
                        .context("/t24/referentiel-clients/v1").provider("admin")
                        .description("Référentiel clients exposé au core bancaire T24")
                        .lifeCycleStatus("PUBLISHED")
                        .resources(List.of(
                                Wso2Resource.builder().methodeHttp("GET").chemin("/clients/{id}").politiqueThrottling("Gold").build(),
                                Wso2Resource.builder().methodeHttp("PUT").chemin("/clients/{id}").politiqueThrottling("Gold").build()
                        ))
                        .policies(List.of("Gold", "Unlimited"))
                        .policiesRequest(List.of("Validate JSON Schema"))
                        .policiesResponse(List.of())
                        .policiesFault(List.of())
                        .securityAuthType("oauth2")
                        .build()
        );
    }

    /** Equivalent d'un GET Postman sur /api/am/publisher/v4/api-products, enrichi du détail de chaque produit */
    public Mono<List<Wso2ApiProductSummary>> listerApiProducts() {
        if (!properties.isEnabled()) {
            log.warn("wso2.enabled=false : retour du jeu de données de simulation pour les API Products");
            return Mono.just(donneesSimulationApiProducts());
        }

        return tokenService.obtenirToken().flatMap(token ->
                client().get()
                        .uri("/api/am/publisher/v4/api-products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .retrieve()
                        .bodyToMono(new ParameterizedTypeReference<Map<String, Object>>() {})
                        .map(this::mapperReponseListeProduits)
                        // IMPORTANT : la liste WSO2 (GET /api-products) ne renvoie QUE
                        // id/name/version/description/state — jamais les API natives
                        // associées ("apis"). Ce champ n'existe que sur le détail
                        // (GET /api-products/{id}), d'où cet enrichissement, comme pour
                        // listerApis()/obtenirDetail() ci-dessus.
                        .flatMap(resumes -> Flux.fromIterable(resumes)
                                .flatMap(resume -> obtenirDetailApiProduct(token, resume.getId())
                                        .defaultIfEmpty(resume))
                                .collectList())
        );
    }

    /** GET /api-products/{id} : récupère les API natives associées ("apis") d'un API Product */
    private Mono<Wso2ApiProductSummary> obtenirDetailApiProduct(String token, String apiProductId) {
        return client().get()
                .uri("/api/am/publisher/v4/api-products/" + apiProductId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<Map<String, Object>>() {})
                .map(this::mapperDetailApiProduct)
                .onErrorResume(e -> {
                    log.warn("Impossible de récupérer le détail (API natives) de l'API Product {} : {}", apiProductId, e.getMessage());
                    return Mono.empty();
                });
    }

    @SuppressWarnings("unchecked")
    private Wso2ApiProductSummary mapperDetailApiProduct(Map<String, Object> detail) {
        List<Map<String, Object>> apisAssociees = (List<Map<String, Object>>) detail.getOrDefault("apis", List.of());
        List<String> idsApisNatives = apisAssociees.stream()
                .map(this::extraireApiIdDepuisAssociation)
                .filter(id -> id != null)
                .collect(Collectors.toList());

        if (!apisAssociees.isEmpty() && idsApisNatives.isEmpty()) {
            // Les entrées "apis" existent mais aucune clé connue n'a permis d'en extraire
            // un identifiant : la version de WSO2 utilise probablement un nom de champ
            // différent. On logue la structure brute d'une entrée pour diagnostiquer
            // rapidement le bon nom de champ plutôt que de deviner à l'aveugle.
            log.warn("API Product '{}' : {} API(s) associée(s) trouvée(s) côté WSO2 mais aucun identifiant "
                            + "n'a pu en être extrait avec les clés connues (apiId/id/apiInfo.id...). "
                            + "Structure brute de la première entrée : {}",
                    detail.get("name"), apisAssociees.size(), apisAssociees.get(0));
        }

        return Wso2ApiProductSummary.builder()
                .id((String) detail.get("id"))
                .name((String) detail.get("name"))
                .version((String) detail.getOrDefault("version", "1.0"))
                .description((String) detail.get("description"))
                .state((String) detail.get("state"))
                .apisNativesWso2Ids(idsApisNatives)
                .build();
    }

    /**
     * Le nom exact du champ portant l'UUID de l'API native associée à un
     * API Product varie selon la version de WSO2 API Manager. On essaie,
     * dans l'ordre, les formes connues : "apiId" à plat, "id" à plat, puis
     * un éventuel objet imbriqué "apiInfo" avec "id" ou "apiId".
     */
    @SuppressWarnings("unchecked")
    private String extraireApiIdDepuisAssociation(Map<String, Object> association) {
        Object apiId = association.get("apiId");
        if (apiId instanceof String s && !s.isBlank()) {
            return s;
        }
        Object id = association.get("id");
        if (id instanceof String s && !s.isBlank()) {
            return s;
        }
        Object apiInfo = association.get("apiInfo");
        if (apiInfo instanceof Map) {
            Map<String, Object> infos = (Map<String, Object>) apiInfo;
            Object infoApiId = infos.get("apiId");
            if (infoApiId instanceof String s && !s.isBlank()) {
                return s;
            }
            Object infoId = infos.get("id");
            if (infoId instanceof String s && !s.isBlank()) {
                return s;
            }
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private List<Wso2ApiProductSummary> mapperReponseListeProduits(Map<String, Object> reponse) {
        List<Map<String, Object>> liste = (List<Map<String, Object>>) reponse.getOrDefault("list", List.of());
        return liste.stream().map(item -> Wso2ApiProductSummary.builder()
                .id((String) item.get("id"))
                .name((String) item.get("name"))
                .version((String) item.getOrDefault("version", "1.0"))
                .description((String) item.get("description"))
                .state((String) item.get("state"))
                .apisNativesWso2Ids(List.of()) // toujours vide au niveau liste ; complété par obtenirDetailApiProduct
                .build()
        ).collect(Collectors.toList());
    }

    /** Jeu de données factice : 2 API Products regroupant les 5 API natives simulées */
    private List<Wso2ApiProductSummary> donneesSimulationApiProducts() {
        return List.of(
                Wso2ApiProductSummary.builder()
                        .id("simprod-0001")
                        .name("Produit-Comptes-Virements")
                        .version("1.0")
                        .description("Regroupe les APIs de virements et de consultation de comptes")
                        .state("PUBLISHED")
                        .apisNativesWso2Ids(List.of("sim-0001", "sim-0002"))
                        .build(),
                Wso2ApiProductSummary.builder()
                        .id("simprod-0002")
                        .name("Produit-Interoperabilite-Externe")
                        .version("1.0")
                        .description("Regroupe les APIs consommées par les systèmes externes myBIAT, SAP et T24")
                        .state("PUBLISHED")
                        .apisNativesWso2Ids(List.of("sim-0003", "sim-0004", "sim-0005"))
                        .build()
        );
    }
}

package com.banque.wso2;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;

/**
 * Obtention et cache du jeton OAuth2 pour l'API Publisher WSO2.
 *
 * Flux :
 *  1. Si client-id/secret absents → Dynamic Client Registration (DCR)
 *  2. POST /oauth2/token (password grant par défaut, ou client_credentials)
 *
 * Le body du token est toujours application/x-www-form-urlencoded (évite 415).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class Wso2TokenService {

    private final Wso2Properties properties;
    private final WebClient.Builder webClientBuilder;

    private String clientId;
    private String clientSecret;
    private String accessToken;
    private Instant expiration = Instant.EPOCH;

    public synchronized Mono<String> obtenirToken() {
        if (accessToken != null && Instant.now().isBefore(expiration.minusSeconds(30))) {
            return Mono.just(accessToken);
        }

        initialiserClientCredentialsSiConfigures();

        Mono<Void> etapeDcr = (clientId == null) ? enregistrerClient() : Mono.empty();
        return etapeDcr.then(demanderToken())
                .doOnError(e -> log.error(
                        "Échec obtention token WSO2 (baseUrl={}, user={}) : {}",
                        properties.getBaseUrl(),
                        properties.getPublisherUsername(),
                        e.getMessage()));
    }

    private void initialiserClientCredentialsSiConfigures() {
        if (clientId == null && StringUtils.hasText(properties.getClientId())
                && StringUtils.hasText(properties.getClientSecret())) {
            this.clientId = properties.getClientId();
            this.clientSecret = properties.getClientSecret();
            log.info("Utilisation des client_id / client_secret fournis dans la configuration (DCR sauté)");
        }
    }

    /** DCR : enregistre une application OAuth2 auprès de WSO2 */
    private Mono<Void> enregistrerClient() {
        String basicAuth = Base64.getEncoder().encodeToString(
                (properties.getPublisherUsername() + ":" + properties.getPublisherPassword())
                        .getBytes(StandardCharsets.UTF_8));

        // grantType multi-valeurs pour permettre password + client_credentials
        Map<String, Object> body = Map.of(
                "clientName", "plateforme-gouvernance",
                "owner", properties.getPublisherUsername(),
                "grantType", "client_credentials password refresh_token",
                "saasApp", true
        );

        String dcrPath = properties.getDcrPath() != null
                ? properties.getDcrPath()
                : "/client-registration/v0.17/register";

        log.info("DCR WSO2 : POST {}{} (user={})", properties.getBaseUrl(), dcrPath, properties.getPublisherUsername());

        return client().post()
                .uri(dcrPath)
                .header(HttpHeaders.AUTHORIZATION, "Basic " + basicAuth)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<Map<String, Object>>() {})
                .doOnNext(reponse -> {
                    this.clientId = stringVal(reponse.get("clientId"));
                    this.clientSecret = stringVal(reponse.get("clientSecret"));
                    if (this.clientId == null || this.clientSecret == null) {
                        throw new IllegalStateException(
                                "Réponse DCR WSO2 incomplète (clientId/clientSecret manquants) : " + reponse);
                    }
                    log.info("DCR WSO2 OK — client_id={}", this.clientId);
                })
                .onErrorMap(WebClientResponseException.class, e ->
                        new IllegalStateException(
                                "DCR WSO2 échoué HTTP " + e.getStatusCode().value()
                                        + " — vérifiez base-url, credentials admin et que le DCR est activé. Corps: "
                                        + e.getResponseBodyAsString(), e))
                .then();
    }

    private Mono<String> demanderToken() {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        String grant = properties.getGrantType() != null ? properties.getGrantType().trim() : "password";
        form.add("grant_type", grant);
        form.add("scope", properties.getScopes());

        if ("password".equalsIgnoreCase(grant)) {
            form.add("username", properties.getPublisherUsername());
            form.add("password", properties.getPublisherPassword());
        }

        String basicAuth = Base64.getEncoder().encodeToString(
                (clientId + ":" + clientSecret).getBytes(StandardCharsets.UTF_8));

        log.debug("Demande token WSO2 grant_type={} scopes={}", grant, properties.getScopes());

        return client().post()
                .uri("/oauth2/token")
                .header(HttpHeaders.AUTHORIZATION, "Basic " + basicAuth)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(BodyInserters.fromFormData(form))
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<Map<String, Object>>() {})
                .map(reponse -> {
                    this.accessToken = stringVal(reponse.get("access_token"));
                    if (this.accessToken == null) {
                        throw new IllegalStateException("Réponse /oauth2/token sans access_token : " + reponse);
                    }
                    int expiresIn = ((Number) reponse.getOrDefault("expires_in", 3600)).intValue();
                    this.expiration = Instant.now().plusSeconds(expiresIn);
                    log.info("Token WSO2 obtenu (expire dans {}s)", expiresIn);
                    return this.accessToken;
                })
                .onErrorMap(WebClientResponseException.class, e ->
                        new IllegalStateException(
                                "Token WSO2 échoué HTTP " + e.getStatusCode().value()
                                        + " — grant=" + grant + ". Corps: " + e.getResponseBodyAsString(), e));
    }

    private static String stringVal(Object o) {
        return o == null ? null : String.valueOf(o);
    }

    private WebClient client() {
        return webClientBuilder.baseUrl(properties.getBaseUrl()).build();
    }
}

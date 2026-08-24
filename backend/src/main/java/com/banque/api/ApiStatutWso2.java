package com.banque.api;

/**
 * Statut tel que renvoyé nativement par WSO2 API Manager (lifecycleState
 * dans la réponse Publisher REST API v4). Reflète l'état de l'API côté
 * WSO2 uniquement — ne pas confondre avec {@link ApiStatutGouvernance}
 * qui est le workflow interne de la banque.
 */
public enum ApiStatutWso2 {
    CREATED,
    PROTOTYPED,
    PUBLISHED,
    DEPRECATED,
    RETIRED,
    BLOCKED
}

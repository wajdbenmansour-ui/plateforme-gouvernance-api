package com.banque.security.model;

/**
 * Rôles applicatifs.
 *
 * Rôles internes :
 *  - ADMIN          : administration complète de la plateforme
 *  - USER_SECURITY  : validation sécurité / Swagger / revue des APIs
 *  - USER_BA        : Business Analyst, consultation du catalogue publié
 *
 * Rôles externes (nécessitent une autorisation avant login effectif) :
 *  - EXTERNAL_MYBIAT : utilisateur du système externe myBIAT
 *  - EXTERNAL_SAP    : utilisateur du système externe SAP (ERP)
 *  - EXTERNAL_T24    : utilisateur du système externe T24 (Temenos, core bancaire)
 *
 * IMPORTANT : SAP et T24 sont deux systèmes distincts (éditeurs différents,
 * usages différents) et sont donc traités comme deux rôles externes
 * séparés, chacun avec son propre espace et son propre catalogue d'APIs.
 */
public enum Role {
    ADMIN,
    USER_SECURITY,
    USER_BA,
    EXTERNAL_MYBIAT,
    EXTERNAL_SAP,
    EXTERNAL_T24;

    public boolean isExternal() {
        return this == EXTERNAL_MYBIAT || this == EXTERNAL_SAP || this == EXTERNAL_T24;
    }

    public boolean isInterne() {
        return !isExternal();
    }
}

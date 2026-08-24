package com.banque.api;

/**
 * Workflow de gouvernance INTERNE à la banque, appliqué par-dessus les
 * APIs importées de WSO2. Ce statut est piloté par la plateforme
 * (revue sécurité, publication) et est indépendant du statut natif WSO2.
 *
 *   CREEE -> EN_REVUE_SECURITE -> APPROUVEE_SECURITE -> PUBLIEE -> DEPRECIEE -> RETIREE
 *                              -> REJETEE_SECURITE
 */
public enum ApiStatutGouvernance {
    CREEE,
    EN_REVUE_SECURITE,
    APPROUVEE_SECURITE,
    REJETEE_SECURITE,
    PUBLIEE,
    DEPRECIEE,
    RETIREE
}

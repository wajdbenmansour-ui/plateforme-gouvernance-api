package com.banque.security.model;

/**
 * Cycle de vie d'un compte utilisateur.
 *
 * Pour un utilisateur INTERNE (ADMIN, USER_SECURITY, USER_BA), le compte
 * est créé directement ACTIF par un administrateur.
 *
 * Pour un utilisateur EXTERNE (myBIAT, SAP T24), le compte passe
 * obligatoirement par EN_ATTENTE_APPROBATION avant de pouvoir se connecter :
 *
 *   EN_ATTENTE_APPROBATION -> ACTIF        (approuvé par un ADMIN)
 *                          -> REJETE       (refusé par un ADMIN)
 *
 *   ACTIF -> DESACTIVE   (désactivation manuelle, ex : fin de contrat/accès)
 *   ACTIF -> VERROUILLE  (verrouillage automatique après échecs de connexion répétés)
 */
public enum UserStatus {
    EN_ATTENTE_APPROBATION,
    ACTIF,
    REJETE,
    DESACTIVE,
    VERROUILLE
}

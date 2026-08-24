package com.banque.wso2;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * Représentation simplifiée d'un API Product WSO2 (concept natif WSO2 :
 * un ensemble de 2 ou plusieurs API natives regroupées derrière un même
 * contrat de souscription), tel que renvoyé par
 * GET /api/am/publisher/v4/api-products.
 *
 * Un API Product n'est JAMAIS créé depuis la plateforme : comme pour les
 * API natives, il est uniquement importé/synchronisé depuis WSO2.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Wso2ApiProductSummary {
    private String id;              // UUID WSO2 de l'API Product
    private String name;
    private String version;
    private String description;
    private String state;           // CREATED, PUBLISHED, ...

    /** Identifiants WSO2 (wso2Id) des API natives qui composent ce produit */
    @Builder.Default
    private List<String> apisNativesWso2Ids = List.of();
}

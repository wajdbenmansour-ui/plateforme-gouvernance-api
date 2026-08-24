package com.banque.apiproduct;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Miroir LOCAL, en lecture seule, d'un API Product WSO2 : un ensemble de
 * 2 ou plusieurs API natives regroupées derrière un même contrat de
 * souscription (concept natif WSO2, PAS une entité inventée par la
 * plateforme).
 *
 * Comme pour {@link com.banque.api.Api}, cette table n'est JAMAIS
 * alimentée manuellement : elle est synchronisée depuis WSO2 par
 * {@link com.banque.wso2.Wso2SyncService} (GET /api-products).
 */
@Entity
@Table(name = "api_products")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApiProduct {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "wso2_id", nullable = false, unique = true, length = 100)
    private String wso2Id;

    @Column(nullable = false, length = 200)
    private String nom;

    @Column(length = 30)
    private String version;

    @Column(length = 1000)
    private String description;

    @Column(name = "statut_wso2", length = 30)
    private String statutWso2;

    /** wso2Id des API natives qui composent ce produit (cf. Api.wso2Id) */
    @ElementCollection
    @CollectionTable(name = "api_product_apis_natives", joinColumns = @JoinColumn(name = "api_product_id"))
    @Column(name = "api_wso2_id")
    @Builder.Default
    private List<String> apisNativesWso2Ids = new ArrayList<>();

    @Column(name = "date_synchronisation", nullable = false)
    private LocalDateTime dateSynchronisation;
}

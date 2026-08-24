package com.banque.wso2;

import com.banque.api.Api;
import com.banque.api.ApiRepository;
import com.banque.api.ApiResource;
import com.banque.api.ApiStatutWso2;
import com.banque.apiproduct.ApiProduct;
import com.banque.apiproduct.ApiProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Synchronise la table locale `apis` à partir de WSO2 :
 *  - une API déjà connue (par wso2Id) est mise à jour (nom, statut WSO2,
 *    ressources, policies...) SANS jamais toucher au statutGouvernance ni
 *    aux autres champs de gouvernance déjà renseignés par la plateforme.
 *  - une API inconnue est insérée avec statutGouvernance = CREEE.
 *
 * C'est la SEULE façon d'introduire une nouvelle API dans la plateforme :
 * il n'existe aucun formulaire "créer une API" côté ADMIN.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class Wso2SyncService {

    private final Wso2Client wso2Client;
    private final ApiRepository apiRepository;
    private final ApiProductRepository apiProductRepository;

    @Transactional
    public int synchroniser() {
        int nombreApis = synchroniserApis();
        synchroniserApiProducts();
        return nombreApis;
    }

    private int synchroniserApis() {
        List<Wso2ApiSummary> apisWso2 = wso2Client.listerApis().block();
        if (apisWso2 == null) {
            return 0;
        }

        int compteur = 0;
        for (Wso2ApiSummary resume : apisWso2) {
            Api api = apiRepository.findByWso2Id(resume.getId()).orElseGet(Api::new);

            boolean nouvelleApi = api.getId() == null;

            api.setWso2Id(resume.getId());
            api.setNom(resume.getName());
            api.setVersion(resume.getVersion());
            api.setContexte(resume.getContext());
            api.setFournisseur(resume.getProvider());
            api.setDescription(resume.getDescription());
            api.setUrlSwagger(resume.getSwaggerUrl());
            api.setUrlEndpoint(resume.getEndpointUrl());
            api.setDateSynchronisation(LocalDateTime.now());
            try {
                api.setStatutWso2(ApiStatutWso2.valueOf(resume.getLifeCycleStatus()));
            } catch (Exception e) {
                log.warn("Statut WSO2 non reconnu pour l'API {} : {}", resume.getId(), resume.getLifeCycleStatus());
            }

            // Ressources (méthodes/chemins/policies par opération) et policies globales,
            // remplacées intégralement à chaque synchro par le contenu WSO2 à jour
            List<ApiResource> resources = resume.getResources().stream()
                    .map(r -> new ApiResource(r.getMethodeHttp(), r.getChemin(), r.getPolitiqueThrottling()))
                    .collect(Collectors.toList());
            api.setResources(new ArrayList<>(resources));
            api.setPolitiques(new ArrayList<>(resume.getPolicies()));
            api.setPolitiquesRequest(new ArrayList<>(resume.getPoliciesRequest()));
            api.setPolitiquesResponse(new ArrayList<>(resume.getPoliciesResponse()));
            api.setPolitiquesFault(new ArrayList<>(resume.getPoliciesFault()));

            // Méthode d'authentification : provient TOUJOURS de l'API WSO2
            // elle-même (jamais saisie manuellement). On ne l'écrase que si
            // WSO2 a effectivement renvoyé une valeur, pour ne pas perdre
            // l'info le temps d'une synchro partielle.
            if (resume.getSecurityAuthType() != null && !resume.getSecurityAuthType().isBlank()) {
                api.setSecurityAuthType(resume.getSecurityAuthType());
            }

            if (nouvelleApi) {
                api.setStatutGouvernance(com.banque.api.ApiStatutGouvernance.CREEE);
            }

            apiRepository.save(api);
            compteur++;
        }

        log.info("Synchronisation WSO2 terminée : {} API(s) traitée(s)", compteur);
        return compteur;
    }

    /**
     * Synchronise la table locale `api_products` à partir de WSO2
     * (GET /api-products). Même principe que synchroniserApis() : jamais
     * de création manuelle, uniquement un reflet de WSO2.
     */
    /**
     * Synchronise la table locale `api_products` à partir de WSO2
     * (GET /api-products). Même principe que synchroniserApis() : jamais
     * de création manuelle, uniquement un reflet de WSO2.
     *
     * IMPORTANT : contrairement à une simple upsert, on supprime aussi les
     * lignes locales dont le wso2Id n'apparaît plus dans la liste WSO2
     * (produit supprimé/renommé côté WSO2, ou résidu d'un ancien test en
     * mode simulation) — sinon d'anciens produits fantômes restent visibles
     * indéfiniment dans le catalogue.
     */
    private void synchroniserApiProducts() {
        List<Wso2ApiProductSummary> produitsWso2 = wso2Client.listerApiProducts().block();
        if (produitsWso2 == null) {
            return;
        }

        java.util.Set<String> wso2IdsActuels = produitsWso2.stream()
                .map(Wso2ApiProductSummary::getId)
                .collect(Collectors.toSet());

        List<ApiProduct> produitsLocaux = apiProductRepository.findAll();
        List<ApiProduct> produitsObsoletes = produitsLocaux.stream()
                .filter(p -> !wso2IdsActuels.contains(p.getWso2Id()))
                .collect(Collectors.toList());
        if (!produitsObsoletes.isEmpty()) {
            log.info("Suppression de {} API Product(s) obsolète(s) (absent(s) de WSO2) : {}",
                    produitsObsoletes.size(),
                    produitsObsoletes.stream().map(ApiProduct::getNom).collect(Collectors.toList()));
            apiProductRepository.deleteAll(produitsObsoletes);
        }

        for (Wso2ApiProductSummary resume : produitsWso2) {
            ApiProduct produit = apiProductRepository.findByWso2Id(resume.getId()).orElseGet(ApiProduct::new);
            produit.setWso2Id(resume.getId());
            produit.setNom(resume.getName());
            produit.setVersion(resume.getVersion());
            produit.setDescription(resume.getDescription());
            produit.setStatutWso2(resume.getState());
            produit.setApisNativesWso2Ids(new ArrayList<>(resume.getApisNativesWso2Ids()));
            produit.setDateSynchronisation(LocalDateTime.now());
            apiProductRepository.save(produit);

            if (resume.getApisNativesWso2Ids().isEmpty()) {
                log.warn("API Product '{}' synchronisé SANS aucune API native associée : vérifier le "
                        + "log précédent (structure brute WSO2) si ce n'est pas attendu.", resume.getName());
            }
        }
        log.info("Synchronisation WSO2 des API Products terminée : {} produit(s) traité(s)", produitsWso2.size());
    }

    /** Synchronisation automatique périodique (voir wso2.sync-cron dans application.yml) */
    @Scheduled(cron = "${wso2.sync-cron:0 */15 * * * *}")
    public void synchronisationAutomatique() {
        if (!wso2Client.isEnabled()) {
            log.debug("wso2.enabled=false : synchronisation automatique ignorée");
            return;
        }
        try {
            synchroniser();
        } catch (Exception e) {
            log.error("Echec de la synchronisation WSO2 automatique", e);
        }
    }
}

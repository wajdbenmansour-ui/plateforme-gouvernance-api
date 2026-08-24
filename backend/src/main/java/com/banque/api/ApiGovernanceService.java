package com.banque.api;

import com.banque.wso2.Wso2Client;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Couche de service exposée aux contrôleurs. Ne crée ni ne modifie
 * jamais la définition d'une API (nom, version, endpoint...) — cette
 * donnée appartient exclusivement à WSO2 et n'est mise à jour que par
 * {@link com.banque.wso2.Wso2SyncService}. Ce service pilote uniquement
 * la couche de gouvernance ajoutée par-dessus.
 */
@Service
@RequiredArgsConstructor
public class ApiGovernanceService {

    private final ApiRepository apiRepository;
    private final Wso2Client wso2Client;

    public List<ApiDto> rechercher(String nom, ApiStatutGouvernance statutGouvernance, ApiStatutWso2 statutWso2) {
        Specification<Api> spec = Specification
                .where(ApiSpecifications.avecNomContenant(nom))
                .and(ApiSpecifications.avecStatutGouvernance(statutGouvernance))
                .and(ApiSpecifications.avecStatutWso2(statutWso2));

        return apiRepository.findAll(spec).stream()
                .map(ApiDto::fromEntity)
                .collect(Collectors.toList());
    }

    /** Catalogue destiné à USER_BA : uniquement les APIs publiées, avec filtre optionnel par nom */
    public List<ApiDto> catalogueBa(String nom) {

    Specification<Api> spec =
            Specification
            .where(ApiSpecifications.avecNomContenant(nom));

    return apiRepository.findAll(spec)
            .stream()
            .map(ApiDto::fromEntity)
            .collect(Collectors.toList());
}


    /** File d'attente destinée à USER_SECURITY : APIs en attente de revue, avec filtre optionnel par nom */
    public List<ApiDto> fileRevueSecurite(String nom) {
        Specification<Api> spec = Specification
                .where(ApiSpecifications.avecStatutGouvernance(ApiStatutGouvernance.EN_REVUE_SECURITE))
                .and(ApiSpecifications.avecNomContenant(nom));
        return apiRepository.findAll(spec).stream()
                .map(ApiDto::fromEntity)
                .collect(Collectors.toList());
    }

    /** Vue scoped pour un utilisateur externe : uniquement les APIs publiées affectées à ce rôle externe (ex : EXTERNAL_SAP), filtre optionnel par nom */
    public List<ApiDto> catalogueExterne(String roleExterne, String nom) {
        Specification<Api> spec = Specification
                .where(ApiSpecifications.affecteeAuRole(roleExterne))
                .and(ApiSpecifications.avecStatutWso2(ApiStatutWso2.PUBLISHED))
                .and(ApiSpecifications.avecNomContenant(nom));
        return apiRepository.findAll(spec).stream()
                .map(ApiDto::fromEntity)
                .collect(Collectors.toList());
    }

    public ApiDto obtenir(Long id) {
        return apiRepository.findById(id)
                .map(ApiDto::fromEntity)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "API introuvable"));
    }

    /**
     * Récupère le contenu Swagger d'une API en passant par le backend
     * (qui détient le token WSO2), plutôt que d'exposer l'URL Publisher
     * WSO2 brute au navigateur (qui renverrait 401 Unauthenticated).
     */
    public String obtenirSwagger(Long id) {
        Api api = trouver(id);
        String contenu = wso2Client.obtenirSwagger(api.getWso2Id()).block();
        if (contenu == null) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Impossible de récupérer le fichier Swagger depuis WSO2 pour cette API");
        }
        return contenu;
    }

    /** ADMIN envoie une API fraîchement importée de WSO2 en revue sécurité */
    @Transactional
    public ApiDto envoyerEnRevueSecurite(Long id) {
        Api api = trouver(id);
        if (api.getStatutGouvernance() != ApiStatutGouvernance.CREEE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Seule une API au statut CREEE peut être envoyée en revue sécurité");
        }
        api.setStatutGouvernance(ApiStatutGouvernance.EN_REVUE_SECURITE);
        return ApiDto.fromEntity(apiRepository.save(api));
    }

    /** USER_SECURITY approuve ou rejette une API en cours de revue */
    @Transactional
    public ApiDto traiterRevueSecurite(Long id, RevueSecuriteRequest decision, String traitePar) {
        Api api = trouver(id);
        if (api.getStatutGouvernance() != ApiStatutGouvernance.EN_REVUE_SECURITE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cette API n'est pas en attente de revue sécurité (statut actuel : " + api.getStatutGouvernance() + ")");
        }

        if (decision.isApprouve()) {
            api.setStatutGouvernance(ApiStatutGouvernance.APPROUVEE_SECURITE);
        } else {
            if (decision.getMotifRejet() == null || decision.getMotifRejet().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le motif de rejet est obligatoire");
            }
            api.setStatutGouvernance(ApiStatutGouvernance.REJETEE_SECURITE);
            api.setMotifRejetSecurite(decision.getMotifRejet());
        }
        api.setDateRevueSecurite(LocalDateTime.now());
        api.setRevuePar(traitePar);

        return ApiDto.fromEntity(apiRepository.save(api));
    }

    /** ADMIN publie une API déjà approuvée sécurité (visible ensuite dans le catalogue BA) */
    @Transactional
    public ApiDto publier(Long id) {
        Api api = trouver(id);
        if (api.getStatutGouvernance() != ApiStatutGouvernance.APPROUVEE_SECURITE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Seule une API approuvée par la sécurité peut être publiée");
        }
        api.setStatutGouvernance(ApiStatutGouvernance.PUBLIEE);
        return ApiDto.fromEntity(apiRepository.save(api));
    }

    @Transactional
    public ApiDto deprecier(Long id) {
        Api api = trouver(id);
        api.setStatutGouvernance(ApiStatutGouvernance.DEPRECIEE);
        return ApiDto.fromEntity(apiRepository.save(api));
    }

    @Transactional
    public ApiDto retirer(Long id) {
        Api api = trouver(id);
        api.setStatutGouvernance(ApiStatutGouvernance.RETIREE);
        return ApiDto.fromEntity(apiRepository.save(api));
    }

    /** USER_SECURITY (ou ADMIN) active/désactive le WAF pour cette API */
    @Transactional
    public ApiDto definirWaf(Long id, boolean actif) {
        Api api = trouver(id);
        api.setWaf(actif);
        return ApiDto.fromEntity(apiRepository.save(api));
    }

    private Api trouver(Long id) {
        return apiRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "API introuvable"));
    }
}

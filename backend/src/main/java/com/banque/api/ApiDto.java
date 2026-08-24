package com.banque.api;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApiDto {
    private Long id;
    private String wso2Id;
    private String nom;
    private String version;
    private String contexte;
    private String fournisseur;
    private String description;
    private ApiStatutWso2 statutWso2;
    private ApiStatutGouvernance statutGouvernance;
    private String urlSwagger;
    private String urlEndpoint;
    private List<String> tagsExternes;

    /** Rôles affectés à cette API (voir Gérer Utilisateurs > affectation de rôle par API) */
    private List<String> rolesAffectes;
    private LocalDateTime dateSynchronisation;
    private LocalDateTime dateRevueSecurite;
    private String revuePar;
    private String motifRejetSecurite;

    /** Ressources (méthode + chemin + policy de throttling par opération) — détail complet ADMIN/BA */
    private List<ApiResourceDto> resources;

    /** Politiques de souscription définies au niveau de l'API (ex : Gold, Silver, Bronze) */
    private List<String> politiques;

    /** Méthode d'authentification métier de l'API (api_key, oauth2, basic, token, ...), extraite de WSO2 */
    private String securityAuthType;

    /** Web Application Firewall activé pour cette API (checked/non-checked) */
    private boolean waf;

    /** Politiques de médiation par flux (colonne "Operation Policies", réservée à l'ADMIN côté UI) */
    private List<String> politiquesRequest;
    private List<String> politiquesResponse;
    private List<String> politiquesFault;

    /** Renseigné uniquement si la dernière tentative de synchronisation WSO2 a rencontré un problème */
    private String avertissementWso2;

    public static ApiDto fromEntity(Api api) {
        return ApiDto.builder()
                .id(api.getId())
                .wso2Id(api.getWso2Id())
                .nom(api.getNom())
                .version(api.getVersion())
                .contexte(api.getContexte())
                .fournisseur(api.getFournisseur())
                .description(api.getDescription())
                .statutWso2(api.getStatutWso2())
                .statutGouvernance(api.getStatutGouvernance())
                .urlSwagger(api.getUrlSwagger())
                .urlEndpoint(api.getUrlEndpoint())
                .tagsExternes(api.getListeTagsExternes())
                .rolesAffectes(api.getRolesAffectes())
                .dateSynchronisation(api.getDateSynchronisation())
                .dateRevueSecurite(api.getDateRevueSecurite())
                .revuePar(api.getRevuePar())
                .motifRejetSecurite(api.getMotifRejetSecurite())
                .resources(api.getResources().stream().map(ApiResourceDto::fromEntity).collect(Collectors.toList()))
                .politiques(api.getPolitiques())
                .securityAuthType(api.getSecurityAuthType())
                .waf(api.isWaf())
                .politiquesRequest(api.getPolitiquesRequest())
                .politiquesResponse(api.getPolitiquesResponse())
                .politiquesFault(api.getPolitiquesFault())
                .build();
    }
}

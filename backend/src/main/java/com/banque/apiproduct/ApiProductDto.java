package com.banque.apiproduct;

import com.banque.api.ApiDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Vue exposée côté API : un API Product avec le détail complet de ses
 * API natives déjà résolu (même structure/affichage que le détail d'une
 * API native, réutilisé tel quel côté frontend).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApiProductDto {
    private Long id;
    private String wso2Id;
    private String nom;
    private String version;
    private String description;
    private String statutWso2;
    private LocalDateTime dateSynchronisation;

    /** API natives composant ce produit, avec tout leur détail (ressources, policies, securityAuth...) */
    private List<ApiDto> apisNatives;
}

package com.banque.apiproduct;

import com.banque.api.Api;
import com.banque.api.ApiDto;
import com.banque.api.ApiRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Catalogue des API Products, ouvert en lecture à tout profil authentifié
 * (voir SecurityConfig : /api/api-products/** -> authenticated()).
 * C'est la vue affichée PAR DÉFAUT à tous les utilisateurs : chaque
 * produit affiche la liste de ses API natives, avec le même détail que
 * la vue "API Natives" déjà développée.
 */
@Service
@RequiredArgsConstructor
public class ApiProductService {

    private final ApiProductRepository apiProductRepository;
    private final ApiRepository apiRepository;

    public List<ApiProductDto> lister(String nom) {
        return apiProductRepository.findAll().stream()
                .filter(p -> nom == null || nom.isBlank() || p.getNom().toLowerCase().contains(nom.toLowerCase()))
                .map(this::versDto)
                .collect(Collectors.toList());
    }

    public ApiProductDto obtenir(Long id) {
        ApiProduct produit = apiProductRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "API Product introuvable"));
        return versDto(produit);
    }

    private ApiProductDto versDto(ApiProduct produit) {
        List<ApiDto> natives = produit.getApisNativesWso2Ids().stream()
                .map(apiRepository::findByWso2Id)
                .filter(java.util.Optional::isPresent)
                .map(java.util.Optional::get)
                .map(ApiDto::fromEntity)
                .collect(Collectors.toList());

        return ApiProductDto.builder()
                .id(produit.getId())
                .wso2Id(produit.getWso2Id())
                .nom(produit.getNom())
                .version(produit.getVersion())
                .description(produit.getDescription())
                .statutWso2(produit.getStatutWso2())
                .dateSynchronisation(produit.getDateSynchronisation())
                .apisNatives(natives)
                .build();
    }
}

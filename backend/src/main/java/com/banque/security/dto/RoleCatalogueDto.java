package com.banque.security.dto;

import com.banque.security.model.RoleCatalogue;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoleCatalogueDto {
    private Long id;
    private String code;
    private String libelle;
    private boolean actifAuthentification;

    public static RoleCatalogueDto fromEntity(RoleCatalogue r) {
        return RoleCatalogueDto.builder()
                .id(r.getId())
                .code(r.getCode())
                .libelle(r.getLibelle())
                .actifAuthentification(r.isActifAuthentification())
                .build();
    }
}

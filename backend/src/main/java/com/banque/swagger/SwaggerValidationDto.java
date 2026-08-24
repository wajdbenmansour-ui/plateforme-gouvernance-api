package com.banque.swagger;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SwaggerValidationDto {
    private Long id;
    private Long apiId;
    private String apiNom;
    private Environnement environnement;
    private boolean valide;
    private String validePar;
    private LocalDateTime dateValidation;
    private String commentaire;

    public static SwaggerValidationDto fromEntity(SwaggerValidation v) {
        return SwaggerValidationDto.builder()
                .id(v.getId())
                .apiId(v.getApi().getId())
                .apiNom(v.getApi().getNom())
                .environnement(v.getEnvironnement())
                .valide(v.isValide())
                .validePar(v.getValidePar())
                .dateValidation(v.getDateValidation())
                .commentaire(v.getCommentaire())
                .build();
    }
}

package com.banque.release;

import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReleaseUpdateDto {
    private Long id;
    private String release;
    private String description;
    private LocalDate dateMiseEnProd;
    private ReleaseStatut statut;
    private String creePar;
    private LocalDateTime dateCreation;
    private List<TacheChecklistDto> tachesChecklist;

    public static ReleaseUpdateDto fromEntity(ReleaseUpdate r) {
        List<TacheChecklistDto> taches = new ArrayList<>();
        if (r.getTachesChecklist() != null) {
            List<TacheChecklist> source = r.getTachesChecklist();
            for (int i = 0; i < source.size(); i++) {
                TacheChecklist t = source.get(i);
                taches.add(TacheChecklistDto.builder()
                        .libelle(t.getLibelle())
                        .coche(t.isCoche())
                        .ordre(i)
                        .build());
            }
        }

        return ReleaseUpdateDto.builder()
                .id(r.getId())
                .release(r.getRelease())
                .description(r.getDescription())
                .dateMiseEnProd(r.getDateMiseEnProd())
                .statut(r.getStatut())
                .creePar(r.getCreePar())
                .dateCreation(r.getDateCreation())
                .tachesChecklist(taches)
                .build();
    }
}

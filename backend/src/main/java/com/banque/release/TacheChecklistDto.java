package com.banque.release;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TacheChecklistDto {
    private String libelle;
    private boolean coche;
    private Integer ordre;
}

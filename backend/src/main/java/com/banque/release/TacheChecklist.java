package com.banque.release;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.*;

/**
 * Une tâche de la checklist MEP, avec état coché persisté en base.
 * L'ordre est géré par @OrderColumn sur la collection (colonne "ordre"),
 * pas par un champ de cet embeddable (évite le conflit de mapping JPA).
 */
@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TacheChecklist {

    @Column(name = "libelle", length = 500)
    private String libelle;

    @Column(name = "coche", nullable = false)
    @Builder.Default
    private boolean coche = false;
}

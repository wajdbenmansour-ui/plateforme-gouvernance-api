package com.banque.release;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "release_updates")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReleaseUpdate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "release_version", nullable = false, length = 50)
    private String release;

    @Column(nullable = false, length = 1000)
    private String description;

    @Column(name = "date_mise_en_prod", nullable = false)
    private LocalDate dateMiseEnProd;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private ReleaseStatut statut = ReleaseStatut.PLANIFIEE;

    @Column(name = "cree_par", nullable = false, length = 100)
    private String creePar;

    /**
     * Checklist persistée. Pas de @OrderColumn : les valeurs NULL sur "ordre"
     * (données existantes) faisaient renvoyer une liste vide à Hibernate.
     * L'ordre d'affichage = ordre de la liste en mémoire / index API.
     */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "release_update_taches", joinColumns = @JoinColumn(name = "release_update_id"))
    @Builder.Default
    private List<TacheChecklist> tachesChecklist = new ArrayList<>();

    @Column(name = "date_creation", nullable = false, updatable = false)
    private LocalDateTime dateCreation;

    @PrePersist
    protected void onCreate() {
        this.dateCreation = LocalDateTime.now();
    }
}

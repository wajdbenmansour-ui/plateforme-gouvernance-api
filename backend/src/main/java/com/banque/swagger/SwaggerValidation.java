package com.banque.swagger;

import com.banque.api.Api;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Suivi, par API et par environnement, de la validation du contrat
 * Swagger effectuée par USER_SECURITY. Affiché comme une checklist
 * coché/décoché par environnement (DEV, TEST, HOTFIX, PROD) dans le
 * dashboard sécurité.
 */
@Entity
@Table(name = "swagger_validations", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"api_id", "environnement"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SwaggerValidation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "api_id", nullable = false)
    private Api api;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Environnement environnement;

    @Column(nullable = false)
    @Builder.Default
    private boolean valide = false;

    @Column(name = "valide_par", length = 100)
    private String validePar;

    @Column(name = "date_validation")
    private LocalDateTime dateValidation;

    @Column(length = 500)
    private String commentaire;
}

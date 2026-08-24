package com.banque.security.dto;

import com.banque.security.model.Role;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/**
 * Décision d'approbation / rejet d'une demande d'accès externe.
 *
 * Lors d'une approbation, l'ADMIN peut (re)affecter le rôle applicatif
 * (typiquement EXTERNAL_MYBIAT / EXTERNAL_SAP / EXTERNAL_T24). Si role
 * est omis, le rôle choisi à l'inscription (dérivé du système d'origine)
 * est conservé.
 */
@Getter
@Setter
public class ApprovalDecisionRequest {

    @NotNull
    private boolean approuve; // true = ACTIF, false = REJETE

    /** Obligatoire si approuve = false */
    private String motifRejet;

    /**
     * Rôle à affecter lors de l'approbation (optionnel).
     * Doit être un rôle externe si l'utilisateur reste externe.
     */
    private Role role;
}

package com.banque.api;

import org.springframework.data.jpa.domain.Specification;

import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;

/**
 * Filtres dynamiques pour le catalogue d'APIs.
 */
public class ApiSpecifications {

    private ApiSpecifications() {}

    public static Specification<Api> avecNomContenant(String nom) {
        return (root, query, cb) -> nom == null || nom.isBlank()
                ? cb.conjunction()
                : cb.like(cb.lower(root.get("nom")), "%" + nom.toLowerCase() + "%");
    }

    public static Specification<Api> avecStatutGouvernance(ApiStatutGouvernance statut) {
        return (root, query, cb) -> statut == null
                ? cb.conjunction()
                : cb.equal(root.get("statutGouvernance"), statut);
    }

    public static Specification<Api> avecStatutWso2(ApiStatutWso2 statut) {
        return (root, query, cb) -> statut == null
                ? cb.conjunction()
                : cb.equal(root.get("statutWso2"), statut);
    }

    /**
     * Visibilité pour un rôle externe (ex EXTERNAL_SAP) :
     * - tag ROLE:EXTERNAL_SAP (affectation admin)
     * - ou tag court SAP / MYBIAT / T24 (cohérent avec systeme origine)
     * - ou EXTERNAL_SAP en clair
     */
    public static Specification<Api> affecteeAuRole(String roleCode) {
        return (root, query, cb) -> {
            if (roleCode == null || roleCode.isBlank()) {
                return cb.disjunction();
            }
            var tags = cb.concat(cb.concat(",", cb.coalesce(root.get("tagsExternes"), "")), ",");
            List<Predicate> preds = new ArrayList<>();
            preds.add(cb.like(tags, "%,ROLE:" + roleCode + ",%"));
            preds.add(cb.like(tags, "%," + roleCode + ",%"));
            // formes courtes : EXTERNAL_SAP -> SAP
            if (roleCode.startsWith("EXTERNAL_")) {
                String court = roleCode.substring("EXTERNAL_".length()); // SAP, MYBIAT, T24
                preds.add(cb.like(tags, "%," + court + ",%"));
            }
            return cb.or(preds.toArray(new Predicate[0]));
        };
    }
}

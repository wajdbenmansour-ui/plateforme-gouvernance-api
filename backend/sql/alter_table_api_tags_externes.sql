-- =====================================================================
-- Elargissement de la colonne apis.tags_externes pour porter, en plus
-- des tags "systeme externe" (MYBIAT, SAP, T24...), les tags "role
-- affecte" prefixes ROLE: (ex: ROLE:USER_BA), afin de rester coherent
-- avec le modele existant plutot que de multiplier les colonnes.
--
-- Exemple de contenu apres affectation de roles :
--   'SAP,MYBIAT,ROLE:USER_BA,ROLE:USER_SECURITY'
--
-- A executer sur l'environnement cible (PostgreSQL). Sans effet si la
-- colonne est deja a la bonne taille (Hibernate ddl-auto=update l'aura
-- deja fait automatiquement en dev/H2).
-- =====================================================================

ALTER TABLE apis
    ALTER COLUMN tags_externes TYPE VARCHAR(500);

COMMENT ON COLUMN apis.tags_externes IS
    'Tags de visibilite/affectation, separes par virgule. Deux familles : '
    'tags systeme externe en clair (MYBIAT, SAP, T24) et tags role prefixes '
    'ROLE: (ex: ROLE:USER_BA), ajoutes/retires via '
    'POST|DELETE /api/admin/apis/{id}/roles/{roleCode}.';

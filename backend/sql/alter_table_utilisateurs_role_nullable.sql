-- =====================================================================
-- Le rôle n'est plus obligatoire à l'inscription externe : il est
-- affecté uniquement par l'ADMIN lors de l'approbation de la demande.
-- Cette migration assouplit la contrainte NOT NULL sur utilisateurs.role.
-- À exécuter une fois sur la base existante (PostgreSQL).
-- =====================================================================

ALTER TABLE utilisateurs ALTER COLUMN role DROP NOT NULL;

COMMENT ON COLUMN utilisateurs.role IS
    'Rôle applicatif. NULL uniquement pour une demande externe EN_ATTENTE_APPROBATION ; '
    'renseigné obligatoirement par l''ADMIN à l''approbation (EXTERNAL_MYBIAT / SAP / T24).';

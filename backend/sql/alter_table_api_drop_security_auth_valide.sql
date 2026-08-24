-- =====================================================================
-- Le champ SecurityAuth n'est PAS une case a cocher : c'est une chaine
-- extraite automatiquement de WSO2 (colonne security_auth_type :
-- api_key / oauth2 / basic / token), jamais saisie ni validee
-- manuellement. L'ancienne colonne booleenne security_auth_valide
-- (validation manuelle par la Securite) est donc supprimee : elle
-- faisait doublon avec security_auth_type et n'a plus d'usage.
-- =====================================================================

ALTER TABLE apis DROP COLUMN IF EXISTS security_auth_valide;

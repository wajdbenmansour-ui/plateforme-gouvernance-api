-- =====================================================================
-- Table `roles` : catalogue des roles applicatifs, consultable et
-- enrichissable depuis "Gerer Utilisateurs" (bouton "+ Nouveau role").
--
-- IMPORTANT : cette table est un CATALOGUE, pas la source de verite du
-- RBAC Spring Security (qui reste l'enum Java com.banque.security.model.Role,
-- utilisee par CustomUserDetailsService/JwtAuthenticationFilter). Un role
-- ajoute ici est immediatement utilisable comme "role affecte" sur une
-- API (voir alter_table_api_tags_externes.sql), mais n'est utilisable
-- pour la connexion qu'apres avoir aussi ete ajoute a l'enum Role et
-- l'application redeployee. La colonne actif_authentification reflete
-- cet etat.
-- =====================================================================

CREATE TABLE IF NOT EXISTS roles (
    id                     BIGSERIAL PRIMARY KEY,
    code                   VARCHAR(50)  NOT NULL UNIQUE,
    libelle                VARCHAR(150) NOT NULL,
    actif_authentification BOOLEAN      NOT NULL DEFAULT FALSE
);

-- Seed des roles deja actifs dans l'enum Role (realise automatiquement au
-- demarrage par DataInitializer si la table est vide ; script fourni ici
-- pour une initialisation manuelle en base de production si necessaire)
INSERT INTO roles (code, libelle, actif_authentification) VALUES
    ('ADMIN',           'Administrateur de la plateforme',           TRUE),
    ('USER_SECURITY',   'Utilisateur Securite (revue/validation)',   TRUE),
    ('USER_BA',         'Business Analyst',                          TRUE),
    ('EXTERNAL_MYBIAT', 'Utilisateur externe myBIAT',                TRUE),
    ('EXTERNAL_SAP',    'Utilisateur externe SAP',                   TRUE),
    ('EXTERNAL_T24',    'Utilisateur externe T24',                   TRUE)
ON CONFLICT (code) DO NOTHING;

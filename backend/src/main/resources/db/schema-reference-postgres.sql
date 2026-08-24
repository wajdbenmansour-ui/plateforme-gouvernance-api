-- =====================================================================
-- Script de référence PostgreSQL — Plateforme de Gouvernance des
-- Integration Layers. Aligné sur les entités JPA actuelles.
--
-- À exécuter dans pgAdmin si vous préférez créer le schéma manuellement
-- plutôt que de laisser Hibernate le générer (ddl-auto=update en dev).
-- En production : ddl-auto=validate → ce schéma doit déjà exister.
--
-- Pré-requis : créer la base au préalable, ex. dans pgAdmin :
--   CREATE DATABASE platform_db;
-- =====================================================================

-- ---------------------------------------------------------------------
-- Module SECURITY : utilisateurs (internes + externes)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS utilisateurs (
    id                  BIGSERIAL PRIMARY KEY,
    username            VARCHAR(100)  NOT NULL UNIQUE,
    password            VARCHAR(255)  NOT NULL,
    email               VARCHAR(150)  NOT NULL UNIQUE,
    nom                 VARCHAR(100)  NOT NULL,
    prenom              VARCHAR(100)  NOT NULL,
    role                VARCHAR(30),   -- null tant que demande externe non approuvée   -- ADMIN, USER_SECURITY, USER_BA, EXTERNAL_MYBIAT, EXTERNAL_SAP, EXTERNAL_T24
    statut              VARCHAR(30)   NOT NULL,   -- EN_ATTENTE_APPROBATION, ACTIF, REJETE, DESACTIVE, VERROUILLE
    externe             BOOLEAN       NOT NULL DEFAULT FALSE,
    systeme_origine     VARCHAR(50),
    motif_demande       VARCHAR(500),
    date_creation       TIMESTAMP     NOT NULL,
    date_approbation    TIMESTAMP,
    approuve_par        VARCHAR(100),
    motif_rejet         VARCHAR(500),
    derniere_connexion  TIMESTAMP,
    tentatives_echouees INT           NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_utilisateurs_role ON utilisateurs(role);
CREATE INDEX IF NOT EXISTS idx_utilisateurs_statut ON utilisateurs(statut);

-- Catalogue des rôles applicatifs (enrichissable depuis "Gérer Utilisateurs")
-- NB : la source de vérité RBAC Spring reste l'enum Java Role.
CREATE TABLE IF NOT EXISTS roles (
    id                     BIGSERIAL PRIMARY KEY,
    code                   VARCHAR(50)  NOT NULL UNIQUE,
    libelle                VARCHAR(150) NOT NULL,
    actif_authentification BOOLEAN      NOT NULL DEFAULT FALSE
);

INSERT INTO roles (code, libelle, actif_authentification) VALUES
    ('ADMIN',           'Administrateur de la plateforme',           TRUE),
    ('USER_SECURITY',   'Utilisateur Securite (revue/validation)',   TRUE),
    ('USER_BA',         'Business Analyst',                          TRUE),
    ('EXTERNAL_MYBIAT', 'Utilisateur externe myBIAT',                TRUE),
    ('EXTERNAL_SAP',    'Utilisateur externe SAP',                   TRUE),
    ('EXTERNAL_T24',    'Utilisateur externe T24',                   TRUE)
ON CONFLICT (code) DO NOTHING;

-- ---------------------------------------------------------------------
-- Module API : miroir LOCAL en lecture seule des APIs WSO2.
-- Alimentée exclusivement par Wso2SyncService (jamais de création manuelle).
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS apis (
    id                       BIGSERIAL PRIMARY KEY,
    wso2_id                  VARCHAR(100)  NOT NULL UNIQUE,
    nom                      VARCHAR(200)  NOT NULL,
    version                  VARCHAR(30)   NOT NULL,
    contexte                 VARCHAR(200),
    fournisseur              VARCHAR(100),
    description              VARCHAR(1000),
    statut_wso2              VARCHAR(30),    -- CREATED, PUBLISHED, DEPRECATED, RETIRED, BLOCKED, PROTOTYPED
    statut_gouvernance       VARCHAR(40)   NOT NULL DEFAULT 'CREEE',
    -- CREEE -> EN_REVUE_SECURITE -> APPROUVEE_SECURITE / REJETEE_SECURITE -> PUBLIEE -> DEPRECIEE -> RETIREE
    url_swagger              VARCHAR(500),
    url_endpoint             VARCHAR(500),
    -- Tags système externe (MYBIAT, SAP, T24) + tags rôle préfixés ROLE: (ex: ROLE:USER_BA)
    tags_externes            VARCHAR(500),
    date_synchronisation     TIMESTAMP     NOT NULL,
    date_revue_securite      TIMESTAMP,
    revue_par                VARCHAR(100),
    motif_rejet_securite     VARCHAR(500),
    -- Méthode d'auth extraite de WSO2 (api_key / oauth2 / basic / token) — jamais saisie manuellement
    security_auth_type       VARCHAR(50),
    -- Web Application Firewall, modifiable par ADMIN / USER_SECURITY
    waf                      BOOLEAN       NOT NULL DEFAULT FALSE
);
CREATE INDEX IF NOT EXISTS idx_apis_statut_gouvernance ON apis(statut_gouvernance);
CREATE INDEX IF NOT EXISTS idx_apis_statut_wso2 ON apis(statut_wso2);

-- Ressources (méthode HTTP + chemin + policy de throttling), importées de WSO2
CREATE TABLE IF NOT EXISTS api_resources (
    api_id                  BIGINT REFERENCES apis(id) ON DELETE CASCADE,
    methode_http            VARCHAR(10),
    chemin                  VARCHAR(300),
    politique_throttling    VARCHAR(50)
);

-- Politiques de souscription/throttling au niveau de l'API (ex : Gold, Silver, Bronze)
CREATE TABLE IF NOT EXISTS api_policies (
    api_id      BIGINT REFERENCES apis(id) ON DELETE CASCADE,
    politique   VARCHAR(50)
);

-- Policies de médiation par flux (Operation Policies WSO2)
CREATE TABLE IF NOT EXISTS api_policies_request (
    api_id      BIGINT REFERENCES apis(id) ON DELETE CASCADE,
    politique   VARCHAR(100)
);
CREATE TABLE IF NOT EXISTS api_policies_response (
    api_id      BIGINT REFERENCES apis(id) ON DELETE CASCADE,
    politique   VARCHAR(100)
);
CREATE TABLE IF NOT EXISTS api_policies_fault (
    api_id      BIGINT REFERENCES apis(id) ON DELETE CASCADE,
    politique   VARCHAR(100)
);

-- ---------------------------------------------------------------------
-- Module API PRODUCTS (concept natif WSO2)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS api_products (
    id                       BIGSERIAL PRIMARY KEY,
    wso2_id                  VARCHAR(100)  NOT NULL UNIQUE,
    nom                      VARCHAR(200)  NOT NULL,
    version                  VARCHAR(30),
    description              VARCHAR(1000),
    statut_wso2              VARCHAR(30),
    date_synchronisation     TIMESTAMP     NOT NULL
);

CREATE TABLE IF NOT EXISTS api_product_apis_natives (
    api_product_id  BIGINT REFERENCES api_products(id) ON DELETE CASCADE,
    api_wso2_id     VARCHAR(100)
);

-- ---------------------------------------------------------------------
-- Module SWAGGER : suivi de validation par environnement (USER_SECURITY)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS swagger_validations (
    id                  BIGSERIAL PRIMARY KEY,
    api_id              BIGINT        NOT NULL REFERENCES apis(id) ON DELETE CASCADE,
    environnement       VARCHAR(20)   NOT NULL,  -- DEV, TEST, HOTFIX, PROD
    valide              BOOLEAN       NOT NULL DEFAULT FALSE,
    valide_par          VARCHAR(100),
    date_validation     TIMESTAMP,
    commentaire         VARCHAR(500),
    UNIQUE (api_id, environnement)
);

-- ---------------------------------------------------------------------
-- Module RELEASE : releases et checklist MEP (ADMIN)
-- Les tâches sont des libellés simples (List<String>) ; le cochage
-- est géré en session côté frontend (pas persisté en base).
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS release_updates (
    id                  BIGSERIAL PRIMARY KEY,
    release_version     VARCHAR(50)   NOT NULL,
    description         VARCHAR(1000) NOT NULL,
    date_mise_en_prod   DATE          NOT NULL,
    statut              VARCHAR(20)   NOT NULL DEFAULT 'PLANIFIEE', -- PLANIFIEE, EN_COURS, TERMINEE, ANNULEE
    cree_par            VARCHAR(100)  NOT NULL,
    date_creation       TIMESTAMP     NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_release_statut ON release_updates(statut);

CREATE TABLE IF NOT EXISTS release_update_taches (
    release_update_id   BIGINT REFERENCES release_updates(id) ON DELETE CASCADE,
    ordre               INTEGER,
    libelle             VARCHAR(500),
    coche               BOOLEAN NOT NULL DEFAULT FALSE
);

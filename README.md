# Plateforme de Gouvernance des Integration Layers

Backend Spring Boot 3.2 (Java 17) + Frontend Angular 17.  
Catalogue API **WSO2 Publisher**, revue sécurité, checklist MEP, RBAC multi-profils.

## Prérequis

- Java 17+, Maven 3.8+, Node.js 18+
- PostgreSQL 14+ (base `platform_db`)
- **WSO2 API Manager** (Publisher accessible, typiquement `https://localhost:9443`)

## Configuration WSO2 (obligatoire pour le catalogue réel)

Dans `backend/src/main/resources/application.yml` ou via variables d’environnement :

| Variable | Défaut | Description |
|----------|--------|-------------|
| `WSO2_ENABLED` | `true` | `true` = appels Publisher réels |
| `WSO2_BASE_URL` | `https://localhost:9443` | URL Carbon / gateway admin (sans `/` final) |
| `WSO2_PUBLISHER_USERNAME` | `admin` | Compte publisher |
| `WSO2_PUBLISHER_PASSWORD` | `admin` | Mot de passe |
| `WSO2_GRANT_TYPE` | `password` | `password` (recommandé) ou `client_credentials` |
| `WSO2_CLIENT_ID` / `WSO2_CLIENT_SECRET` | (vide) | Optionnel : saute le DCR si fournis |

Flux d’auth vers WSO2 :

1. **DCR** `POST /client-registration/v0.17/register` (si pas de client_id)
2. **Token** `POST /oauth2/token` (password grant + scopes Publisher)
3. **APIs** `GET /api/am/publisher/v4/apis` puis détail `/apis/{id}`

Certificats auto-signés : `wso2.trust-all-certs=true` (déjà activé).

### Vérifier WSO2 avant de lancer

```bash
# DCR + token (exemple curl)
curl -k -u admin:admin -H "Content-Type: application/json" \
  -d '{"clientName":"test","owner":"admin","grantType":"client_credentials password refresh_token","saasApp":true}' \
  https://localhost:9443/client-registration/v0.17/register

# Lister les APIs Publisher (avec un Bearer token obtenu)
curl -k -H "Authorization: Bearer <TOKEN>" \
  https://localhost:9443/api/am/publisher/v4/apis
```

## Démarrage

### 1. PostgreSQL

```sql
CREATE DATABASE platform_db;
```

### 2. Backend

```bash
cd backend
# optionnel si WSO2 n'est pas sur localhost:9443
export WSO2_BASE_URL=https://VOTRE_HOTE:9443
export WSO2_PUBLISHER_USERNAME=admin
export WSO2_PUBLISHER_PASSWORD=admin

mvn spring-boot:run
# http://localhost:8081
```

Comptes seed (profil `dev`) :

| Username | Mot de passe | Rôle |
|----------|--------------|------|
| admin | Admin@2026 | ADMIN |
| security1 | Security@2026 | USER_SECURITY |
| ba1 | Ba@2026 | USER_BA |

### 3. Frontend

```bash
cd frontend
npm install
npm start
# http://localhost:4200
```

### 4. Synchroniser les APIs WSO2

Connecté en **ADMIN** → action « Synchroniser / Rafraîchir depuis WSO2 »  
(ou `POST /api/admin/wso2/synchroniser` avec JWT admin).

Les APIs apparaissent dans le catalogue local (statut gouvernance `CREEE`), prêtes pour la revue sécurité / publication.

## Rôles

- **ADMIN** : sync WSO2, users, rôles, releases, publication, affectation de rôles aux API
- **USER_SECURITY** : revue sécurité, WAF, checklist Swagger
- **USER_BA** : catalogue publié
- **EXTERNAL_*** : catalogue filtré par tag (MYBIAT / SAP / T24)

## Sécurité (déjà en place)

- Mutations API protégées par `@PreAuthorize`
- `DataInitializer` uniquement en profil `dev`
- Schéma SQL de référence aligné sur les entités JPA
"# plateforme-gouvernance-api" 

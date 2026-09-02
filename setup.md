# Installation et configuration — LeatherFactory ERP

Guide d'installation et de démarrage de l'application **LeatherFactory ERP**, l'ERP de Mégisserie North Africa (MNA).

## 1. Architecture

- **Frontend :** React 19 + TypeScript + Vite — port `5173`
- **Backend :** Spring Boot 4.1 + Java 25 — port `8080`
- **API :** REST, session serveur
- **Persistance :** Spring Data JPA / Hibernate (`validate`)
- **Migrations :** Flyway — seule source de vérité du schéma
- **Base de données :** PostgreSQL 18, base `leather_factory`, utilisateur applicatif `leather_admin`

Détail des modules et du modèle de sécurité : [docs/architecture.md](docs/architecture.md) et
[docs/roles-permissions.md](docs/roles-permissions.md).

## 2. Prérequis Windows

1. JDK 25
2. PostgreSQL 18
3. Node.js 24 ou plus récent, avec npm

Maven n'a pas besoin d'être installé : le projet utilise `mvnw.cmd`.

```powershell
java -version
node --version
npm --version
psql --version
```

## 3. Démarrage

Depuis la racine du projet :

```powershell
.\scripts\start_application.ps1
```

Ou, sans dépendre de la stratégie d'exécution PowerShell :

```cmd
scripts\start_application.cmd
```

Le script :

1. démarre le service PostgreSQL s'il est arrêté ;
2. **détecte automatiquement le port PostgreSQL** parmi 5432, 5433 et 5434 ;
3. crée le rôle `leather_admin` et la base `leather_factory` s'ils n'existent pas ;
4. lance Spring Boot, qui applique les migrations Flyway manquantes.

Le mot de passe du compte administrateur PostgreSQL `postgres` n'est demandé que pour vérifier ou
créer le rôle et la base.

Pour forcer un port :

```powershell
.\scripts\start_application.ps1 -PostgresPort 5433
```

Pour réutiliser une base déjà préparée sans toucher au rôle ni à la base :

```powershell
.\scripts\start_application.ps1 -SkipDatabaseInitialization
```

Puis, dans un second terminal :

```powershell
cd frontend
npm install
npm run dev
```

Application : `http://localhost:5173`. Vite redirige les appels `/api` vers `http://localhost:8080`.

## 4. Migrations Flyway

**Flyway s'exécute à chaque démarrage**, sur une base neuve comme sur une base existante. C'est la
seule manière d'empêcher une base de dériver du dépôt.

Les bases installées avant la version actuelle portent des empreintes calculées sur des migrations
qui ont depuis été retouchées. `common/FlywayMigrationConfiguration` exécute donc un `repair` avant
chaque `migrate` : l'historique est réaligné automatiquement, sans toucher aux données.

> Ne modifiez jamais une migration déjà appliquée en production. Ajoutez un fichier `V<n+1>__*.sql`.

Les migrations se trouvent dans `backend/src/main/resources/db/migration/`.

## 5. Initialisation manuelle de PostgreSQL

Si vous ne souhaitez pas utiliser le script de démarrage :

```powershell
.\scripts\setup_database.ps1 -PostgresPort 5433
```

Ce script ne crée que le rôle et la base vide. Le script SQL `database/init.sql` fait la même chose
depuis `psql`. **Aucun des deux ne crée de table** : le schéma appartient à Flyway.

Valeurs par défaut :

```text
Base                 : leather_factory
Utilisateur          : leather_admin
Mot de passe         : leather_admin
```

Changez ce mot de passe en production et fournissez-le via `DATABASE_PASSWORD`.

## 6. Configuration Spring Boot

`backend/src/main/resources/application.properties` lit trois variables d'environnement :

```powershell
$env:DATABASE_URL="jdbc:postgresql://localhost:5433/leather_factory"
$env:DATABASE_USERNAME="leather_admin"
$env:DATABASE_PASSWORD="votre_mot_de_passe"
```

Le script de démarrage renseigne `DATABASE_URL` automatiquement à partir du port détecté.

## 7. Première connexion

```text
Utilisateur : admin
Mot de passe : rafik
```

**Changez ce mot de passe avant toute mise en production**, via le panneau de profil (icône
utilisateur en haut à droite).

### Créer les comptes des deux sites

Connecté en administrateur, ouvrez **Utilisateurs & rôles** et créez :

- un compte `RESPONSABLE_PRODUCTION` pour l'usine ;
- un compte `COMPTABLE` pour le siège administratif.

Le rôle détermine les écrans visibles **et** les API autorisées. Un responsable production n'a accès
ni aux ventes, ni à la comptabilité, ni aux indicateurs financiers du tableau de bord — ces montants
ne sont même pas calculés par le serveur pour lui. Il accède en revanche aux achats. Voir
[docs/roles-permissions.md](docs/roles-permissions.md).

## 8. Jeu de démonstration

Pour remplir une base neuve avec des données cohérentes — réceptions multi-qualités, lots composés de
plusieurs achats, chaîne de production complète, finitions répétées, ventes et charges :

```powershell
python scripts\donnees_demonstration.py
```

Le script passe uniquement par l'API : chaque règle métier est donc réellement appliquée. Il ajoute
des données sans rien supprimer ; l'en-tête du fichier indique comment vider les tables
d'exploitation au préalable.

## 9. Structure du projet

```text
leather_factory/
├── backend/     API Spring Boot, un package par module métier
├── frontend/    Application React (app / components / features / lib / styles / types)
├── database/    Initialisation PostgreSQL
├── scripts/     Démarrage et configuration Windows
├── docs/        Documentation métier et technique
├── README.md
└── setup.md
```

## 10. Workflow métier

```text
Achat / Réception  (une ligne par qualité, prix par qualité)
       ↓
  Mise en lots     (même espèce, même qualité ; une ligne peut servir plusieurs lots)
       ↓
    Lot reçu
       ↓
    Rivière
       ↓
   Wet Blue (ABC, D ou E)
       ↓
 ┌─────┴─────┐
 ↓           ↓
Vente     Routanage
             ↓
          Finition
             ↓
           Vente
```

La **mise en lots** regroupe tout ou partie d'une ou plusieurs réceptions en un lot de production ;
c'est le lot qui traverse ensuite la chaîne. Chaque étape ouvre une **fiche de production**
imprimable, complétée par ses résultats une fois le foulon terminé. La **mise à l'eau n'est pas une étape séparée** : elle est intégrée à la
Rivière. Le Wet Blue issu de
la Rivière peut être vendu directement ou poursuivre vers le Routanage.

## 11. Commandes quotidiennes

| Action | Commande |
| --- | --- |
| Démarrage complet | `.\scripts\start_application.ps1` |
| Backend seul | `cd backend; .\mvnw.cmd spring-boot:run` |
| Frontend seul | `cd frontend; npm run dev` |
| Tests backend | `cd backend; .\mvnw.cmd test` |
| Build frontend | `cd frontend; npm run build` |
| Lint frontend | `cd frontend; npm run lint` |

## 12. Dépannage

### PostgreSQL n'est pas trouvé

```powershell
Get-Service -Name "postgresql-x64-*"
```

Aucun résultat : installez PostgreSQL 18.

### `psql` n'est pas reconnu

```powershell
$env:PATH += ";C:\Program Files\PostgreSQL\18\bin"
```

### La connexion à PostgreSQL échoue

```powershell
Test-NetConnection localhost -Port 5433
```

Vérifiez ensuite `DATABASE_URL`, `DATABASE_USERNAME` et `DATABASE_PASSWORD`.

### Le démarrage s'arrête sur une erreur Flyway

Le `repair` automatique couvre les empreintes divergentes. Une migration en échec (`success = false`
dans `flyway_schema_history`) demande en revanche une correction manuelle du fichier SQL fautif avant
de relancer.

### Hibernate signale une différence de schéma

Hibernate est en `validate` : l'entité et la table ne concordent pas. Ajoutez une migration
`V<n+1>__*.sql` — ne modifiez jamais les tables à la main.

### Windows bloque les scripts `.ps1`

```cmd
scripts\start_application.cmd
```

Ce fichier lance PowerShell avec une stratégie limitée au processus. Ou débloquez une fois :

```powershell
Unblock-File .\scripts\start_application.ps1
Unblock-File .\scripts\setup_database.ps1
```

## 13. Qualité métier

La qualité est strictement limitée à **ABC**, **D** et **E**. Les anciennes valeurs `A`, `B` et `C`
sont fusionnées en `ABC` par la migration `V9`, appliquée automatiquement au démarrage.

# Architecture

## Stack

- **Backend** : Java 25 / Spring Boot / Spring Data JPA / Flyway
- **Frontend** : React 19 / TypeScript / Vite
- **Base de données** : PostgreSQL 18

## Découpage en modules métier

L'ERP couvre quatre modules fonctionnels, répartis sur deux sites : l'**usine** (traitement des
peaux) et le **siège administratif** (achats, ventes, comptabilité).

| Module | Package backend | Écran React |
| --- | --- | --- |
| Utilisateurs et rôles | `auth` | `features/users` |
| Production | `lots` | `features/production`, `features/lots` |
| Stock produits | `stock` | `features/stocks` |
| Stock chimique | `chemicals` | `features/stocks` |
| Achats | `purchases` | `features/purchases` |
| Ventes | `sales` | `features/sales` |
| Comptabilité | `accounting` | `features/accounting` |
| Pilotage | `dashboard`, `notifications` | `features/dashboard` |

Chaque package backend contient son entité, son repository, son service, son contrôleur et ses DTO.
Il n'existe pas de package transverse `api` : `common` ne porte que la configuration web, le
calendrier métier et la gestion des erreurs.

## Frontend

```text
frontend/src/
  app/          coquille applicative, session, permissions, navigation, notifications
  components/   composants d'interface réutilisables (Card, Kpi, Badge, Modal, Drawer…)
  features/     un dossier par module métier, un écran par dossier
  lib/          client HTTP, hook de chargement, formatage
  styles/       jetons de design, base, mise en page, composants
  types/        vocabulaire métier partagé avec l'API
```

Aucun écran ne charge une ressource qu'il n'a pas le droit de lire : `WorkspaceContext` et
`useResource` conditionnent l'appel réseau à la permission portée par la session.

## Sécurité et rôles

Trois rôles, décrits en détail dans [roles-permissions.md](roles-permissions.md) :

- `ADMINISTRATEUR` — direction, accès complet ;
- `RESPONSABLE_PRODUCTION` — usine, aucune donnée commerciale ni financière ;
- `COMPTABLE` — siège administratif, aucune saisie de production.

Un rôle est défini par un ensemble de `Permission`. À la connexion, la session reçoit une autorité
`ROLE_*` et une autorité `PERM_*` par permission ; `SecurityConfig` n'exprime ses règles qu'en
termes de permissions. Ajouter un rôle revient donc à déclarer ses permissions dans `UserRole`.

`SessionIntegrityFilter` reconstruit ces autorités depuis la base à chaque requête : une session
ouverte ne survit ni à la désactivation d'un compte ni à un changement de rôle.

Le tableau de bord illustre le principe : le bloc financier n'est pas masqué côté React, il vaut
`null` et n'est jamais calculé lorsque le rôle ne porte pas `DASHBOARD_FINANCE`.

## Flux métier

```text
Achat fournisseur → Lot reçu → Rivière → Wet Blue ─┬─→ Vente
                                                   └─→ Routanage → Finition → Vente
```

La Rivière produit le Wet Blue et lui attribue une qualité **ABC**, **D** ou **E**. Il n'existe
aucune étape séparée de mise à l'eau : elle fait partie de la Rivière.

Les étapes sont strictement ordonnées : le backend refuse un Routanage sans Rivière et une Finition
sans Routanage, et rejette toute étape déjà enregistrée pour le lot.

## Stock

Le stock produit est porté par `lot_quality_balances` : une ligne par lot, étape, type de produit et
qualité, avec les quantités disponibles en pièces, kilogrammes et pieds carrés.

Une vente décrémente cette ligne sans faire passer le lot entier au statut vendu : le stock restant
peut poursuivre le flux de production.

L'unité de vente est déduite du produit — Wet Blue ovin et caprin à la pièce, tout le reste au pied
carré.

## Comptabilité

La comptabilité ne duplique aucune donnée : le chiffre d'affaires vient de `sales`, le coût matière
de `lots.purchase_amount`, et seules les charges d'exploitation sont saisies dans `expenses`. Le
journal et le compte de résultat sont dérivés de ces trois sources sur la période demandée, dans le
fuseau `Africa/Tunis` (`common/BusinessCalendar`).

## Schéma de base de données

Flyway est la seule source de vérité du schéma et s'exécute à chaque démarrage, base neuve comme
base existante. Hibernate est en `validate` et ne modifie jamais le schéma.

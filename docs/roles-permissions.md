# Rôles et permissions

L'ERP sert deux sites : l'**usine**, où les peaux brutes sont traitées, et le **siège
administratif**, où sont gérés les achats, les ventes et la comptabilité. Les rôles reflètent cette
séparation.

## Rôles

| Rôle | Site | Rôle métier |
| --- | --- | --- |
| `ADMINISTRATEUR` | les deux | Direction. Accès complet, seul habilité à gérer les comptes et les rôles. |
| `RESPONSABLE_PRODUCTION` | usine | Saisit les réceptions, compose les lots, pilote la production et les stocks. **Aucun accès aux ventes ni à la comptabilité.** |
| `COMPTABLE` | siège | Achats, ventes et comptabilité. Aucune saisie de production. |

## Matrice des permissions

| Permission | Administrateur | Responsable production | Comptable |
| --- | :---: | :---: | :---: |
| `DASHBOARD_VIEW` — tableau de bord opérationnel | ✔ | ✔ | ✔ |
| `DASHBOARD_FINANCE` — CA, achats, charges, résultat | ✔ | — | ✔ |
| `LOTS_VIEW` — lots et traçabilité | ✔ | ✔ | ✔ |
| `LOTS_COMPOSE` — mise en lots des réceptions | ✔ | ✔ | — |
| `PRODUCTION_MANAGE` — saisie des traitements | ✔ | ✔ | — |
| `STOCK_VIEW` — stock produits et chimique | ✔ | ✔ | ✔ |
| `STOCK_CHEMICALS_MANAGE` — entrées de stock chimique | ✔ | ✔ | — |
| `PURCHASES_VIEW` / `PURCHASES_MANAGE` — achats et montants fournisseurs | ✔ | ✔ | ✔ |
| `SALES_VIEW` / `SALES_MANAGE` — ventes clients | ✔ | — | ✔ |
| `ACCOUNTING_VIEW` / `ACCOUNTING_MANAGE` — journal et charges | ✔ | — | ✔ |
| `USERS_MANAGE` — comptes et rôles | ✔ | — | — |

## Ce que le responsable production ne voit pas

L'isolement n'est pas cosmétique : le serveur refuse les requêtes correspondantes.

- `GET`/`POST /api/sales/**` → **403**
- `GET /api/receptions` → **200** — reliquats disponibles pour la mise en lots
- `/api/accounting/**` → **403**
- `/api/users/**` → **403**
- `GET /api/dashboard` → **200**, mais `finance` vaut `null` : aucun montant en dinars n'apparaît sur
  son tableau de bord. Les chiffres ne sont ni calculés ni transmis.

> Les achats sont en revanche **accessibles au responsable production, montants compris** : c'est un
> choix explicite, l'écran Achats appartenant au groupe Usine. Le cloisonnement financier ne porte
> donc plus que sur les ventes, la comptabilité et les indicateurs du tableau de bord.

Le lot reste visible pour la production (`LotResponse` n'expose ni `purchaseAmount` ni prix), ce qui
lui permet de travailler sans jamais voir la valeur commerciale du lot.

## Mise en œuvre

- `auth/Permission` : l'ensemble des droits élémentaires.
- `auth/UserRole` : chaque rôle déclare son ensemble de permissions. **C'est le seul endroit à
  modifier pour ajouter un rôle ou déplacer un droit.**
- `auth/SessionAuthentication` : à la connexion, la session reçoit `ROLE_<rôle>` et une autorité
  `PERM_<permission>` par droit.
- `auth/SecurityConfig` : la matrice HTTP n'est exprimée qu'en permissions, jamais en rôles codés en
  dur.
- `auth/SessionIntegrityFilter` : à chaque requête authentifiée, les autorités sont reconstruites
  depuis la base. Une session ouverte ne survit ni à la désactivation du compte ni à un changement de
  rôle, et un compte désactivé reçoit immédiatement un **401**.
- Côté React, `app/navigation.ts` associe chaque écran à une permission et
  `WorkspaceContext`/`useResource` n'émettent aucune requête pour une ressource non autorisée.

## Garde-fous sur les comptes

- Le dernier administrateur actif ne peut être ni désactivé ni rétrogradé.
- Le mot de passe est stocké en BCrypt ; un utilisateur change le sien via `PUT /api/profile/password`
  en fournissant l'ancien, un administrateur peut le réinitialiser via
  `PUT /api/users/{id}/password`.
- CIN et téléphone sont validés côté API et côté base (contraintes `chk_user_cin`, `chk_user_phone`).

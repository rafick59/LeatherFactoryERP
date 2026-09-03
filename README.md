# LeatherFactory ERP — Mégisserie North Africa (MNA)

ERP de gestion d'une tannerie qui achète des peaux brutes (bovins, ovins, caprins) et les vend en
cuir fini. L'application couvre les deux sites de l'entreprise : l'**usine**, où les peaux sont
traitées, et le **siège administratif**, qui gère les achats, les ventes et la comptabilité.

Développé avec **Spring Boot + React/TypeScript** sur **PostgreSQL**.

Le logiciel s'appelle **LeatherFactory ERP** ; l'entreprise qu'il sert, **Mégisserie North Africa
(MNA)**. Logo, couleurs et fichiers : [docs/branding.md](docs/branding.md).

## Modules

| Module | Contenu |
| --- | --- |
| **Utilisateurs et rôles** | Comptes, rôles, permissions appliquées côté serveur |
| **Production** | Mise en lots → Rivière → Routanage → Finition. Fiche de production en deux temps, imprimable en PDF |
| **Stock** | Peaux brutes, Wet Blue, cuir routané, cuir fini, produits chimiques |
| **Achats / Ventes** | Réceptions fournisseurs autonomes, ventes clients par lot et par qualité |
| **Comptabilité** | Journal, charges d'exploitation, marge et compte de résultat |

## Rôles

| Rôle | Périmètre |
| --- | --- |
| `ADMINISTRATEUR` | Accès complet ; seul habilité à gérer les comptes et les rôles |
| `RESPONSABLE_PRODUCTION` | Usine : achats, mise en lots, production, stocks. **Aucun accès aux ventes, à la comptabilité ni aux indicateurs financiers du tableau de bord** |
| `COMPTABLE` | Siège : achats, ventes, comptabilité. Aucune saisie de production |

Le cloisonnement est appliqué par le serveur, pas seulement dans l'interface : les endpoints
correspondants répondent **403**, et le bloc financier du tableau de bord n'est même pas calculé pour
un rôle qui n'y a pas droit. Détail complet : [docs/roles-permissions.md](docs/roles-permissions.md).

## Structure

```text
leather_factory/
├── backend/     API Spring Boot — un package par module métier
├── frontend/    React 19 + TypeScript + Vite
├── database/    Initialisation PostgreSQL
├── scripts/     Démarrage et configuration Windows
└── docs/        Documentation métier et technique
```

Détail de l'architecture : [docs/architecture.md](docs/architecture.md).

## Démarrage

```powershell
.\scripts\start_application.ps1
```

```powershell
cd frontend
npm install
npm run dev
```

Application sur `http://localhost:5173`, API sur `http://localhost:8080`.
Installation détaillée et dépannage : [setup.md](setup.md).

## Flux métier

```text
Achat (plusieurs qualités) ─┐
                            ├─→ Mise en lots → Lot → Rivière → Wet Blue ─┬─→ Vente
Achat (plusieurs qualités) ─┘                                            └─→ Routanage → Finition → Vente
```

Un achat porte **une ligne par qualité**, chacune avec sa quantité et son prix. Une ligne peut être
**répartie sur plusieurs lots**, et un lot ne regroupe que des peaux de **même espèce et même
qualité**. La mise en lots est l'étape qui sépare la réception de la production.

La Rivière produit le Wet Blue et lui attribue une qualité **ABC**, **D** ou **E**. Il n'existe
aucune étape séparée de mise à l'eau : elle fait partie de la Rivière. Le Wet Blue peut être vendu
immédiatement ou poursuivre vers le Routanage.

Les étapes sont strictement ordonnées côté serveur : ni Routanage sans Rivière, ni Finition sans
Routanage. La Rivière et le Routanage passent au foulon et ne s'enregistrent qu'une fois ; la
**Finition travaille à l'outil et se répète**, chaque passage ayant son opérateur et son outil.

## API

```text
POST   /api/login                        GET    /api/lots
GET    /api/me                           GET    /api/lots/{id}/history
POST   /api/logout                       POST   /api/lots/{id}/treatments
PUT    /api/profile                      GET    /api/products
PUT    /api/profile/password             GET    /api/chemicals
GET    /api/users                        GET    /api/chemicals/catalog
GET    /api/users/roles                  POST   /api/chemicals
POST   /api/users                        POST   /api/chemicals/{id}/stock
PUT    /api/users/{id}                   GET    /api/purchases
PUT    /api/users/{id}/status            POST   /api/purchases
                                         GET    /api/receptions
                                         POST   /api/lots
                                         GET    /api/lots/{id}/composition
                                         GET    /api/lots/{id}/dossier.pdf
                                         GET    /api/treatments/pending
                                         GET    /api/treatments/{id}
                                         GET    /api/treatments/{id}/sheet.pdf
                                         PUT    /api/treatments/{id}/results
PUT    /api/users/{id}/password          GET    /api/sales
GET    /api/dashboard                    POST   /api/sales
GET    /api/notifications                GET    /api/accounting/summary
POST   /api/notifications/{key}/read     GET    /api/accounting/ledger
POST   /api/notifications/read           GET    /api/accounting/expenses
                                         GET    /api/accounting/expense-categories
                                         POST   /api/accounting/expenses
                                         DELETE /api/accounting/expenses/{id}
```

## Prérequis

JDK 25 · PostgreSQL 18 · Node.js 24+ · npm

## Conventions

- **Flyway est la seule source de vérité du schéma** et s'exécute à chaque démarrage. Hibernate est
  en `validate`. Pour changer le schéma, ajoutez une migration `V<n+1>__*.sql` ; ne modifiez jamais
  une migration déjà appliquée.
- Un rôle se définit par ses permissions dans `auth/UserRole` — c'est le seul endroit à modifier pour
  ajouter un rôle ou déplacer un droit.
- La qualité métier est strictement `ABC`, `D` ou `E`.
- Un achat porte une ligne par qualité ; une ligne peut alimenter plusieurs lots.
- Un lot ne regroupe que des peaux de **même espèce et même qualité d'achat**.
- Le nombre de peaux est saisi à l'achat pour **toutes** les espèces, bovin compris.
- La sortie Rivière exige la surface en **pi²** pour toutes les espèces, saisie manuellement.
- Aux étapes suivantes, la surface d'entrée est héritée de l'étape précédente et la surface de sortie
  est saisie par qualité.
- Le poids est relevé à l'achat pour toutes les espèces ; seule la facturation diffère.
- Les notifications sont déduites de l'état courant et ne sont pas stockées ; seule leur lecture
  l'est, par utilisateur. Leur clé porte l'état de la situation, si bien qu'avoir lu « traitement
  en cours » ne fait pas taire le « traitement terminé » qui appelle une saisie.
- Une fiche de production s'ouvre au lancement du foulon et se referme à la saisie des résultats ;
  le lot ne franchit l'étape qu'à ce second temps.

# LeatherFactoryERP — ERP de tannerie

ERP de gestion d'une tannerie qui achète des peaux brutes (bovins, ovins, caprins) et les vend en
cuir fini. L'application couvre les deux sites de l'entreprise : l'**usine**, où les peaux sont
traitées, et le **siège administratif**, qui gère les achats, les ventes et la comptabilité.

Développé avec **Spring Boot + React/TypeScript** sur **PostgreSQL**.

## Modules

| Module | Contenu |
| --- | --- |
| **Utilisateurs et rôles** | Comptes, rôles, permissions appliquées côté serveur |
| **Production** | Réception → Rivière → Routanage → Finition, traçabilité complète par lot |
| **Stock** | Peaux brutes, Wet Blue, cuir routané, cuir fini, produits chimiques |
| **Achats / Ventes** | Réceptions fournisseurs, ventes clients par lot et par qualité |
| **Comptabilité** | Journal, charges d'exploitation, marge et compte de résultat |

## Rôles

| Rôle | Périmètre |
| --- | --- |
| `ADMINISTRATEUR` | Accès complet ; seul habilité à gérer les comptes et les rôles |
| `RESPONSABLE_PRODUCTION` | Usine : production, lots, stocks. **Aucun accès aux ventes, aux achats, à la comptabilité ni aux chiffres financiers du tableau de bord** |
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
Achat fournisseur → Lot reçu → Rivière → Wet Blue ─┬─→ Vente
                                                   └─→ Routanage → Finition → Vente
```

La Rivière produit le Wet Blue et lui attribue une qualité **ABC**, **D** ou **E**. Il n'existe
aucune étape séparée de mise à l'eau : elle fait partie de la Rivière. Le Wet Blue peut être vendu
immédiatement ou poursuivre vers le Routanage.

Les étapes sont strictement ordonnées côté serveur : ni Routanage sans Rivière, ni Finition sans
Routanage, ni double saisie d'une même étape.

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
PUT    /api/users/{id}/password          GET    /api/sales
GET    /api/dashboard                    POST   /api/sales
GET    /api/notifications                GET    /api/accounting/summary
                                         GET    /api/accounting/ledger
                                         GET    /api/accounting/expenses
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

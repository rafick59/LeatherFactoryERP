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
| Mise en lots | `purchases` | `features/batching` |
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
  styles/       jetons de design, base, mise en page, composants, formulaires
  types/        vocabulaire métier partagé avec l'API
```

Toute surcouche — fenêtre modale, tiroir, panneau de notifications — se ferme à la touche **Échap**
via `lib/useEscapeKey`. `Overlay` prend le focus à l'ouverture pour que le raccourci fonctionne sans
avoir cliqué à l'intérieur.

Le thème suit trois états — automatique, clair, sombre — via `app/ThemeToggle`, qui les fait tourner
d'un clic et annonce le suivant dans une infobulle. En mode automatique
aucun attribut n'est posé sur `<html>` et la feuille de style retombe sur `prefers-color-scheme` ;
sinon `data-theme` tranche. Les mêmes variables sont redéfinies dans les deux cas et nulle part
ailleurs.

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
Achat (plusieurs qualités) ─┐
                            ├─→ Mise en lots → Lot → Rivière → Wet Blue ─┬─→ Vente
Achat (plusieurs qualités) ─┘                                            └─→ Routanage → Finition → Vente
```

Un achat porte **une ligne par qualité**, chacune avec sa quantité et son prix. Une ligne peut être
**répartie sur plusieurs lots**, et un lot ne regroupe que des peaux de **même espèce et même
qualité**. La mise en lots est l'étape qui sépare la réception de la production.

La Rivière produit le Wet Blue et lui attribue une qualité **ABC**, **D** ou **E**. La répartition
porte le nombre de peaux **et la surface en pi²**, saisis manuellement, quelle que soit l'espèce.

Aux étapes suivantes, la surface **d'entrée** est reprise du stock de l'étape précédente et la
surface **de sortie** est saisie qualité par qualité : le travail humide fait varier la surface, et
c'est elle qui suit le produit jusqu'à la vente. `moveCurrentBalances` refuse de faire avancer un
stock dont la surface de sortie n'a pas été déclarée.

Le nombre de peaux et la surface sont **deux quantités indépendantes**, mesurées et stockées
séparément de la fin de Rivière jusqu'à la vente : le système ne dérive jamais l'une de l'autre.
`SaleUnit.forProduct` décide seulement laquelle des deux la vente décompte — la pièce pour le Wet
Blue ovin et caprin, le pied carré partout ailleurs.

Un lot dont le foulon tourne n'accepte que la saisie des résultats de son étape en cours : il
disparaît de la liste des lots lançables tant que sa fiche est `EN_COURS`. Il n'existe
aucune étape séparée de mise à l'eau : elle fait partie de la Rivière.

Les étapes sont strictement ordonnées : le backend refuse un Routanage sans Rivière et une Finition
sans Routanage, et rejette toute étape non répétable déjà enregistrée pour le lot.

## Règle du flux

La sortie d'une étape est l'entrée de la suivante :

```text
entrée Rivière   → sortie Rivière   → Wet Blue
entrée Routanage → sortie Routanage → cuir routané
entrée Finition  → sortie Finition  → cuir fini
```

| Étape | Poste | Répétable | Statut requis |
| --- | --- | :---: | --- |
| Rivière | foulon | non | `RECU` |
| Routanage | foulon | non | `RIVIERE` |
| Finition | **outil**, pas de foulon | **oui** | `ROUTANAGE` ou `FINI` |

La Finition se répète autant de fois que le lot le demande — chaque passage porte son opérateur et son
outil. Une finition supplémentaire repart du cuir déjà fini, faute de stock restant à l'étape
précédente. Un lot n'accepte jamais deux fiches ouvertes à la fois : le poste en cours doit rendre
ses résultats avant qu'une nouvelle étape puisse démarrer.

## Fiche de production en deux temps

Un traitement dure d'une heure à plusieurs jours : ses résultats ne sont pas connus au lancement.

1. `POST /api/lots/{id}/treatments` ouvre la fiche avec les paramètres d'entrée — début, durée,
   opérateur, foulon, poids, eau, température et pH de départ, produits chimiques. Les produits sont
   déduits du stock immédiatement, puisqu'ils sont versés au foulon. La fiche est
   `EN_COURS` et **le lot ne change pas d'étape**.
2. `PUT /api/treatments/{id}/results` enregistre la sortie, les pertes, la température et le pH de
   fin, ainsi que la qualité de sortie. La fiche passe `TERMINE`, les soldes de stock sont créés et
   le lot franchit alors l'étape.

Deux documents imprimables, tous deux générés par PDFBox côté serveur pour rester identiques d'un
poste à l'autre :

- `GET /api/treatments/{id}/sheet.pdf` — la **fiche de production** d'une étape, disponible dès le
  lancement du foulon (`lots/TreatmentSheetPdf`) ;
- `GET /api/lots/{id}/dossier.pdf` — le **dossier du lot** : composition et fournisseurs d'origine,
  chaque étape avec ses paramètres et sa chimie, le stock obtenu et le journal complet
  (`lots/LotDossierPdf`, assemblé par `purchases/LotDossierService`). Il est réimprimé à chaque
  clôture d'étape et accompagne physiquement le lot dans l'atelier.

Les polices Standard 14 de PDFBox se limitent à WinAnsi, alors que le catalogue chimique est écrit
en Unicode — Ca(OH)₂, Na₂CO₃, (NH₄)₂SO₄. `lots/PdfText` transpose indices, exposants et ponctuation
typographique, et écarte tout caractère restant : sans cela la génération échoue en cours de page.
`PdfTextTest` vérifie que l'intégralité du catalogue reste imprimable.

`expected_end_at` = début + durée alimente les notifications : `NotificationService` signale les
fiches dont le foulon est arrivé à terme et attend des résultats. La notification porte l'identifiant
de la fiche, ce qui permet à React d'ouvrir directement le formulaire de résultats.

## Stock

Le stock produit est porté par `lot_quality_balances` : une ligne par lot, étape, type de produit et
qualité, avec les quantités disponibles en pièces, kilogrammes et pieds carrés.

Une vente décrémente cette ligne sans faire passer le lot entier au statut vendu : le stock restant
peut poursuivre le flux de production.

L'unité de vente est déduite du produit — Wet Blue ovin et caprin à la pièce, tout le reste au pied
carré.

## Achats et mise en lots

Un achat (`purchases`) est une réception fournisseur : l'en-tête porte le fournisseur, l'espèce et la
date, tandis que `purchase_lines` porte **une ligne par qualité**, avec sa quantité, son poids et son
prix propre. Le poids est relevé pour toutes les espèces ; seule la facturation diffère, au
kilogramme pour le bovin et à la pièce pour l'ovin et le caprin. Le montant de l'achat est la somme de ses lignes.

`lot_allocations` enregistre la quantité prélevée sur une ligne d'achat pour constituer un lot. Une
ligne peut donc alimenter plusieurs lots, et un lot se composer de plusieurs lignes — à condition
qu'elles partagent l'espèce et la qualité. Le poids affecté suit la proportion de peaux prélevées.

`GET /api/receptions` expose les reliquats encore disponibles : c'est l'unité que l'atelier
sélectionne dans l'écran de mise en lots. `GET /api/lots/{id}/composition` fait le chemin inverse et
retourne les réceptions — donc les fournisseurs — à l'origine d'un lot ; l'écran de production s'en
sert pour rappeler d'où viennent les peaux avant de lancer un foulon.

## Comptabilité

La comptabilité ne duplique aucune donnée : le chiffre d'affaires vient de `sales`, le coût matière
de `purchases`, et seules les charges d'exploitation sont saisies dans `expenses`. Le
journal et le compte de résultat sont dérivés de ces trois sources sur la période demandée, dans le
fuseau `Africa/Tunis` (`common/BusinessCalendar`).

## Schéma de base de données

Flyway est la seule source de vérité du schéma et s'exécute à chaque démarrage, base neuve comme
base existante. Hibernate est en `validate` et ne modifie jamais le schéma.

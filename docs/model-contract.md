# Contrat métier et cohérence des modèles

## Principe

Le schéma PostgreSQL géré par Flyway, les entités Spring Boot, les DTO REST et les types TypeScript doivent décrire exactement le même métier.

## Flux de production

`ACHATS → MISE EN LOTS → RECU → RIVIERE → ROUTANAGE → FINI`

Un achat porte une ligne par qualité (`purchase_lines`), chacune avec sa quantité et son prix. Une
ligne se répartit sur un ou plusieurs lots via `lot_allocations` ; un lot ne regroupe que des peaux de
même espèce et de même qualité. Le nombre de peaux est saisi à l'achat pour toutes les espèces, y
compris le bovin facturé au kilogramme.

Une fiche de production (`treatment_records`) est `EN_COURS` tant que ses résultats ne sont pas
saisis ; le lot ne franchit l'étape qu'au passage en `TERMINE`.

La Rivière et le Routanage passent au foulon (`drum_number`) et ne s'enregistrent qu'une fois par
lot. La Finition travaille à l'outil (`tool_name`, sans foulon) et se répète : plusieurs fiches de
finition peuvent coexister pour un même lot, chacune avec son opérateur et son outil.

Il n'existe pas d'étape séparée « Mise à l'eau ».

## Produit issu de Rivière

La sortie de **Rivière** est un produit intermédiaire **Wet Blue**.
Chaque stock Wet Blue possède une classe qualité obligatoire : **ABC, D ou E**.
Chaque ligne de qualité porte obligatoirement une surface en **pi²**, quelle que soit l'espèce :
c'est la mesure qui suit le produit jusqu'à la vente. Elle est redéclarée à la sortie de chaque
étape, la surface d'entrée étant celle de l'étape précédente.

Le nombre de peaux et la surface sont indépendants : **une peau ne vaut pas un pied carré**, et
aucune conversion implicite n'existe entre les deux.

Après la Rivière, deux possibilités existent :

1. vendre le Wet Blue directement ;
2. conserver le stock et le faire passer au Routanage.

Une vente à Rivière ne fait pas avancer le lot entier : elle diminue uniquement le stock disponible pour la qualité concernée. Le reliquat peut toujours poursuivre la production.

## Stock par lot

`lot_quality_balances` représente le stock réellement disponible, par :

- lot ;
- étape (`RIVIERE`, `ROUTANAGE`, `FINITION`) ;
- type de produit (`WET_BLUE`, `CUIR_ROUTANE`, `CUIR_FINI`) ;
- qualité (`ABC`, `D`, `E`) ;
- nombre de pièces ;
- kilogrammes ;
- pieds carrés.

Le classement qualité est donc attaché au produit, et non simplement au lot d'origine.

## Progression

- Réception : aucune marchandise transformée n'est encore créée dans `lot_quality_balances`.
- Rivière : création du stock `WET_BLUE` et de sa répartition A/B/C/D/E.
- Routanage : déplacement du stock Wet Blue restant vers `CUIR_ROUTANE`, en conservant la qualité.
- Finition : déplacement du stock restant vers `CUIR_FINI`, en conservant la qualité.

## Ventes

Une vente contient obligatoirement :

- le lot ;
- l'étape de production ;
- la qualité ;
- la quantité ;
- le prix unitaire.

La vente décrémente le stock de la combinaison lot + étape + qualité. Le statut de production du lot ne devient pas `VENDU` lorsqu'une vente partielle est effectuée.

Unités actuellement appliquées :

- Rivière / Wet Blue : kilogrammes ;
- Routanage : kilogrammes ;
- Finition : pieds carrés.

## Qualité

La nomenclature officielle est exclusivement : `ABC`, `D`, `E`.
Les anciennes valeurs `premier`, `deuxieme`, `troisieme` sont converties par la migration V3 vers `A`, `B`, `C`, puis fusionnées en `ABC` par la migration V9.

## Source de vérité

Le schéma runtime est défini par :

`backend/src/main/resources/db/migration/`

Les DTO REST et les interfaces TypeScript doivent rester alignés sur ce schéma et sur les entités JPA.


## Vocabulaire canonique

Les valeurs métier suivantes ne doivent plus être recopiées sous forme de chaînes libres dans le code : `HideKind`, `QualityGrade`, `PurchaseQuality`, `ProductStage`, `ProductType`, `LotStatus`, `TreatmentStage`, `SaleUnit`, `UserRole`, `Permission` et `ExpenseCategory`.

La base persiste les valeurs canoniques et ajoute des contraintes `CHECK`; Spring Boot les mappe avec des enums Java; React les consomme comme unions TypeScript depuis `frontend/src/types/domain.ts`. Les libellés d'interface restent centralisés côté présentation.

Les rôles sont particulièrement protégés : l’interface masque les menus, mais Spring Security contrôle aussi les endpoints. Un responsable production ne peut donc pas contourner la restriction en appelant directement l’API ventes/utilisateurs.

# Étude de référence : Antara et TPCS

## Ce qui inspire LeatherFactory ERP

Les références publiques décrivent Antara comme un ERP/MES spécialisé tannerie : stock, traçabilité, qualité, planification, formulation chimique et coûts de production. TPCS met particulièrement en avant les recettes mises à l’échelle, les job cards, le suivi des lots, les stocks par stade/grade, les rendements, rebuts, retouches et coûts par opération.

- [Antara — présentation SystemHaus](https://systemhaus.com.br/en/antara/sobre)
- [Antara — fonctionnalités](https://www.systemhaus.com.br/en/antara/principais-funcionalidades)
- [Antara — packages](https://www.systemhaus.com.br/en/antara/pacotes)
- [TPCS — ERP tannerie](https://tpcstech.com/tannery-erp/)
- [TPCS — ERP/MES/WMS et fonctionnalités](https://tpcstech.com/)

## Adaptation sans capteurs

Les intégrations de balances, automates, scanners, RFID, stations de mesure ou saisie automatique sont exclues. Le même contrôle est conservé grâce à des fiches manuelles obligatoires : responsable, horodatage, foulon/poste, mesures constatées, produits chimiques, quantités en entrée/sortie, pertes, observations et validation.

| Domaine | Première version LeatherFactory ERP | Évolution ERP |
|---|---|---|
| Lots et stock | Réception manuelle, type de peau, poids, pièces, statut | Emplacements, grades, origine, épaisseur, vieillissement |
| Production | Rivière, routanage, finition | Ordres de fabrication, planification, fractionnement, reprise et sous-traitance |
| Chimie | Produits, seuils, entrée manuelle, consommation | Lots chimiques, recettes versionnées, besoins prévisionnels |
| Qualité | Notes d’opérateur, rendement et pertes | Checklists, défauts, acceptation/rejet, réaffectation de grade |
| Coûts | Base de consommation disponible | Main-d’œuvre, énergie, frais de foulon, coût par lot/article/couleur |
| Commercial | À venir | Commandes, allocation du stock fini, expédition, facturation |

## Ordre de livraison proposé

1. Référentiels et droits : utilisateurs, fournisseurs, clients, machines, articles, grades, défauts.
2. Réception, stock et généalogie complète d’un lot.
3. Recettes versionnées et job cards de production.
4. Contrôle qualité, rendements, retouches et coût de revient.
5. Achats, ventes, expédition, rapports et comptabilité.

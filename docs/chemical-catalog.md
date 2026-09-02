# Catalogue chimique LeatherFactory ERP

Le catalogue couvre les 11 étapes communiquées pour la tannerie : dessalage/trempage, épilage/pelanage, déchaulage/confitage, dégraissage, picklage, tannage, neutralisation, retannage, teinture, nourriture/graissage et finissage de surface.

Les produits prédéfinis sont identifiés par des IDs stables et sont créés automatiquement dans `chemical_products` s’ils ne sont pas déjà présents. Aucun nouveau schéma SQL n’est requis pour cette intégration : le stock reste l’entité persistée, tandis que les métadonnées de catalogue réutilisables sont centralisées dans `ChemicalCatalog`.

Les formulations et marques commerciales viennent de la liste fournie pendant l’intégration. Le logiciel les traite comme des références de catalogue et ne déduit pas de dosage opératoire automatiquement.


### Formules dynamiques
La colonne `treatment_records.chemical_formula` est conservée. Elle est générée automatiquement à partir des produits chimiques consommés pendant chaque traitement, sous la forme `Produit*quantité unité + Produit*quantité unité`. Elle pourra servir de base à des recettes/formules réutilisables et ajustables dynamiquement.

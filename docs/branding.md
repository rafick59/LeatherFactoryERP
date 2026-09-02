# Identité visuelle

Deux noms cohabitent et ne sont pas interchangeables :

| | Nom | Où il apparaît |
| --- | --- | --- |
| Le logiciel | **LeatherFactory ERP** | Surtitre de la barre latérale et de l'écran de connexion, titres de la documentation |
| L'entreprise | **Mégisserie North Africa (MNA)** | Nom principal dans l'interface, onglet du navigateur, en-tête de tous les PDF |

Côté serveur, les deux chaînes sont dans [`common/Branding`](../backend/src/main/java/com/leatherfactoryerp/common/Branding.java) : une fiche de production circule dans l'atelier et un dossier de lot accompagne la marchandise, ils nomment donc l'entreprise, pas l'outil.

## Le symbole

Un monogramme **M** crème posé sur un carré vert dégradé, souligné d'une bande de cuir dorée. Le tracé est volontairement pauvre en détail : il reste lisible en favicon 16 px, ce que ne permettaient pas les silhouettes de peau essayées auparavant.

| Rôle | Couleur |
| --- | --- |
| Fond, dégradé | `#237f65` → `#124838` |
| Monogramme | `#f4efe3` |
| Bande de cuir | `#c9922f` |
| Texte, version claire | `#0d221d` / `#5f7a70` |
| Texte, version sombre | `#f2f8f4` / `#9dbdb0` |

## Les fichiers

Tout est dans `frontend/public/`. **Les SVG sont la source de vérité.**

| Fichier | Usage |
| --- | --- |
| `logo-mna-mark.svg` | Symbole seul — favicon, et référence dont tout le reste dérive |
| `logo-mna-light.svg` / `-dark.svg` | Signature complète, 560 × 128, pour fond clair ou fond sombre |
| `logo-mna-mark.png` | 1024 × 1024, icône iOS et usages bureautiques |
| `logo-mna-light.png` / `-dark.png` | 1680 × 384, fond transparent |

Dans l'application, le symbole n'est pas chargé depuis ce dossier mais transcrit dans [`components/BrandMark`](../frontend/src/components/BrandMark.tsx) : il s'affiche sur l'écran de connexion, avant toute requête réseau réussie, et ne doit pas dépendre d'un aller-retour.

## Regénérer les PNG

Après toute retouche du symbole, reporter le changement dans `BrandMark`, puis :

```powershell
java scripts\LogoGen.java frontend\public
```

Le générateur redessine le symbole avec les mêmes primitives que le SVG et compose la signature avec Segoe UI, là où les SVG demandent Manrope — la police n'étant pas distribuée avec le projet.

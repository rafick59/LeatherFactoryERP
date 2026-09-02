import type { IconName } from '../components/Icon'
import type { Permission } from '../types/domain'

export type ScreenId =
  | 'dashboard' | 'purchases' | 'batching' | 'lots' | 'production' | 'stocks' | 'sales' | 'accounting' | 'users'

export interface NavEntry {
  id: ScreenId
  label: string
  title: string
  description: string
  icon: IconName
  /** Écran affiché seulement si le rôle porte cette permission — elle garde aussi l'API côté serveur. */
  permission: Permission
  group: 'Usine' | 'Administratif' | 'Pilotage'
}

export const NAVIGATION: NavEntry[] = [
  {
    id: 'purchases', label: 'Achats', title: 'Achats fournisseurs', group: 'Usine',
    description: 'Réceptions de peaux brutes, réparties par qualité.',
    icon: 'purchases', permission: 'PURCHASES_VIEW',
  },
  {
    id: 'batching', label: 'Mise en lots', title: 'Mise en lots', group: 'Usine',
    description: 'Regrouper les réceptions en lots de production, par espèce et par qualité d’achat.',
    icon: 'scale', permission: 'LOTS_COMPOSE',
  },
  {
    id: 'production', label: 'Production', title: 'Atelier de production', group: 'Usine',
    description: 'Fiches de production : lancement du foulon puis saisie des résultats.',
    icon: 'production', permission: 'PRODUCTION_MANAGE',
  },
  {
    id: 'stocks', label: 'Stocks', title: 'Stocks', group: 'Usine',
    description: 'Peaux brutes, Wet Blue, cuir fini et produits chimiques.',
    icon: 'stocks', permission: 'STOCK_VIEW',
  },
  {
    id: 'lots', label: 'Suivi lots', title: 'Suivi des lots', group: 'Usine',
    description: 'Parcours complet de chaque lot, opérateurs, paramètres et consommations chimiques.',
    icon: 'lots', permission: 'LOTS_VIEW',
  },
  {
    id: 'sales', label: 'Ventes', title: 'Ventes clients', group: 'Administratif',
    description: 'Wet Blue, cuir routané et cuir fini vendus par lot et par qualité.',
    icon: 'sales', permission: 'SALES_VIEW',
  },
  {
    id: 'accounting', label: 'Comptabilité', title: 'Comptabilité', group: 'Administratif',
    description: 'Journal, charges d’exploitation et compte de résultat.',
    icon: 'accounting', permission: 'ACCOUNTING_VIEW',
  },
  {
    id: 'dashboard', label: 'Tableau de bord', title: 'Tableau de bord', group: 'Pilotage',
    description: 'Activité de la tannerie en un coup d’œil.',
    icon: 'dashboard', permission: 'DASHBOARD_VIEW',
  },
  {
    id: 'users', label: 'Utilisateurs', title: 'Utilisateurs & rôles', group: 'Pilotage',
    description: 'Comptes, rôles et droits d’accès de l’ERP.',
    icon: 'users', permission: 'USERS_MANAGE',
  },
]

export const visibleNavigation = (permissions: Permission[]) =>
  NAVIGATION.filter(entry => permissions.includes(entry.permission))

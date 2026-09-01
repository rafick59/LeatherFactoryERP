import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import type { ReactNode } from 'react'
import { erpApi } from '../lib/api'
import type { AppNotification, Chemical, Lot, ProductInventory } from '../types/domain'
import { useSession } from './SessionContext'

interface WorkspaceValue {
  lots: Lot[]
  chemicals: Chemical[]
  products: ProductInventory[]
  notifications: AppNotification[]
  loading: boolean
  error: string
  reload: () => Promise<void>
}

const WorkspaceContext = createContext<WorkspaceValue | null>(null)

export function useWorkspace() {
  const value = useContext(WorkspaceContext)
  if (!value) throw new Error('useWorkspace doit être utilisé dans un WorkspaceProvider.')
  return value
}

/**
 * Données partagées par plusieurs écrans. Chaque ressource n'est demandée que si
 * le rôle courant en a le droit, pour éviter tout 403 inutile.
 */
export function WorkspaceProvider({ children }: { children: ReactNode }) {
  const { can } = useSession()
  const canSeeLots = can('LOTS_VIEW')
  const canSeeStock = can('STOCK_VIEW')

  const [lots, setLots] = useState<Lot[]>([])
  const [chemicals, setChemicals] = useState<Chemical[]>([])
  const [products, setProducts] = useState<ProductInventory[]>([])
  const [notifications, setNotifications] = useState<AppNotification[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const reload = useCallback(async () => {
    setLoading(true)
    try {
      const [nextLots, nextChemicals, nextProducts, nextNotifications] = await Promise.all([
        canSeeLots ? erpApi.lots() : Promise.resolve([]),
        canSeeStock ? erpApi.chemicals() : Promise.resolve([]),
        canSeeStock ? erpApi.products() : Promise.resolve([]),
        erpApi.notifications(),
      ])
      setLots(nextLots)
      setChemicals(nextChemicals)
      setProducts(nextProducts)
      setNotifications(nextNotifications)
      setError('')
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Serveur indisponible.')
    } finally {
      setLoading(false)
    }
  }, [canSeeLots, canSeeStock])

  useEffect(() => { void reload() }, [reload])

  const value = useMemo<WorkspaceValue>(
    () => ({ lots, chemicals, products, notifications, loading, error, reload }),
    [lots, chemicals, products, notifications, loading, error, reload],
  )

  return <WorkspaceContext.Provider value={value}>{children}</WorkspaceContext.Provider>
}

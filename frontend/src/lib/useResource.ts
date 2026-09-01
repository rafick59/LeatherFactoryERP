import { useCallback, useEffect, useRef, useState } from 'react'

interface ResourceState<T> {
  data: T | null
  error: string
  loading: boolean
  reload: () => Promise<void>
}

/**
 * Charge une ressource distante. `enabled` à false laisse la ressource vide sans
 * appeler l'API : c'est ainsi qu'un rôle sans permission n'émet jamais la requête.
 */
export function useResource<T>(loader: () => Promise<T>, deps: unknown[] = [], enabled = true): ResourceState<T> {
  const [data, setData] = useState<T | null>(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(enabled)
  const loaderRef = useRef(loader)
  loaderRef.current = loader

  const reload = useCallback(async () => {
    if (!enabled) return
    setLoading(true)
    try {
      setData(await loaderRef.current())
      setError('')
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Serveur indisponible.')
    } finally {
      setLoading(false)
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [enabled, ...deps])

  useEffect(() => { void reload() }, [reload])

  return { data, error, loading, reload }
}

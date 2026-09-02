import { useEffect } from 'react'

/**
 * Ferme une surcouche à la touche Échap. Le gestionnaire est posé en phase de capture
 * et s'arrête au premier niveau : deux panneaux superposés ne se referment pas d'un coup.
 */
export function useEscapeKey(onEscape: () => void, active = true) {
  useEffect(() => {
    if (!active) return
    const handle = (event: KeyboardEvent) => {
      if (event.key !== 'Escape' || event.defaultPrevented) return
      event.preventDefault()
      onEscape()
    }
    window.addEventListener('keydown', handle)
    return () => window.removeEventListener('keydown', handle)
  }, [onEscape, active])
}

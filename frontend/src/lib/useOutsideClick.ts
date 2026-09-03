import { useEffect } from 'react'
import type { RefObject } from 'react'

/**
 * Referme un panneau flottant dès qu'on clique ailleurs, pendant de {@link useEscapeKey}.
 *
 * <p>L'écoute se fait sur `pointerdown` plutôt que sur `click` : le panneau doit se fermer
 * au moment où le doigt se pose, avant qu'un bouton situé dessous ne reçoive le clic. Elle
 * est posée en phase de capture pour rester insensible aux gestionnaires qui arrêtent la
 * propagation en chemin.
 */
export function useOutsideClick(
  ref: RefObject<HTMLElement | null>,
  onOutside: () => void,
  active = true,
) {
  useEffect(() => {
    if (!active) return
    const handle = (event: PointerEvent) => {
      const target = event.target
      if (target instanceof Node && ref.current?.contains(target)) return
      onOutside()
    }
    window.addEventListener('pointerdown', handle, true)
    return () => window.removeEventListener('pointerdown', handle, true)
  }, [ref, onOutside, active])
}

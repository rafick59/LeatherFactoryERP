import { useEffect, useState } from 'react'

/**
 * Suit une media query depuis React.
 *
 * <p>La barre latérale se réduit soit parce que l'utilisateur le demande, soit parce que
 * l'écran est trop étroit. Faire porter les deux cas par la même classe évite d'écrire
 * la présentation réduite en double — une fois dans une règle, une fois dans un
 * `@media` — et permet au bouton de disparaître quand le choix ne lui appartient plus.
 */
export function useMediaQuery(query: string): boolean {
  const [matches, setMatches] = useState(() => window.matchMedia(query).matches)

  useEffect(() => {
    const list = window.matchMedia(query)
    const onChange = () => setMatches(list.matches)
    onChange()
    list.addEventListener('change', onChange)
    return () => list.removeEventListener('change', onChange)
  }, [query])

  return matches
}

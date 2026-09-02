import { useEffect, useState } from 'react'
import { Icon } from '../components/Icon'
import type { IconName } from '../components/Icon'

const STORAGE_KEY = 'erp-theme'

export type ThemeMode = 'auto' | 'light' | 'dark'

/** Le clic fait tourner le cycle dans cet ordre. */
const CYCLE: ThemeMode[] = ['auto', 'light', 'dark']

const MODES: Record<ThemeMode, { icon: IconName; label: string; action: string }> = {
  auto: { icon: 'contrast', label: 'Thème automatique', action: 'Suivre le système' },
  light: { icon: 'sun', label: 'Mode clair', action: 'Passer en mode clair' },
  dark: { icon: 'moon', label: 'Mode sombre', action: 'Passer en mode sombre' },
}

const readStored = (): ThemeMode => {
  try {
    const stored = localStorage.getItem(STORAGE_KEY)
    return stored === 'light' || stored === 'dark' ? stored : 'auto'
  } catch {
    return 'auto'
  }
}

/**
 * Bascule automatique → clair → sombre. Un seul bouton, pas de menu : l'icône montre
 * le thème appliqué et l'infobulle annonce celui que le prochain clic mettra en place.
 */
export function ThemeToggle() {
  const [mode, setMode] = useState<ThemeMode>(readStored)

  useEffect(() => {
    const root = document.documentElement
    if (mode === 'auto') root.removeAttribute('data-theme')
    else root.setAttribute('data-theme', mode)
    try { localStorage.setItem(STORAGE_KEY, mode) } catch { /* stockage indisponible */ }
  }, [mode])

  const next = CYCLE[(CYCLE.indexOf(mode) + 1) % CYCLE.length]
  const current = MODES[mode]

  return (
    <span className="tooltip-anchor">
      <button
        type="button" className="btn btn-secondary btn-icon"
        onClick={() => setMode(next)}
        aria-label={`${current.label}. ${MODES[next].action}`}
      >
        <Icon name={current.icon} size={16} />
      </button>
      <span className="tooltip" role="tooltip">
        <strong>{current.label}</strong>
        <small>{MODES[next].action}</small>
      </span>
    </span>
  )
}

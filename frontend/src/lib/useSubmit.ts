import { useCallback, useState } from 'react'
import type { FormEvent } from 'react'
import { ApiError } from './api'

interface SubmitState {
  /** Vrai pendant l'appel réseau : sert à désactiver le bouton d'envoi. */
  busy: boolean
  /** Erreur ne visant aucun champ précis, à afficher en bandeau. */
  formError: string
  /** Message de validation à poser sous le champ nommé, s'il y en a un. */
  errorFor: (field: string) => string | undefined
  submit: (event: FormEvent) => void
  reset: () => void
}

/**
 * Enveloppe la soumission d'un formulaire : état d'envoi, et routage de l'erreur
 * serveur soit vers le champ qu'elle désigne, soit vers le bandeau du formulaire.
 */
export function useSubmit(action: () => Promise<void>, fallbackMessage: string): SubmitState {
  const [busy, setBusy] = useState(false)
  const [failure, setFailure] = useState<{ field?: string; message: string } | null>(null)

  const submit = useCallback((event: FormEvent) => {
    event.preventDefault()
    setBusy(true)
    setFailure(null)
    void action()
      .catch((cause: unknown) => {
        if (cause instanceof ApiError) {
          setFailure({ field: cause.field, message: cause.message })
        } else {
          setFailure({ message: cause instanceof Error ? cause.message : fallbackMessage })
        }
      })
      .finally(() => setBusy(false))
  }, [action, fallbackMessage])

  return {
    busy,
    formError: failure && !failure.field ? failure.message : '',
    errorFor: field => (failure?.field === field ? failure.message : undefined),
    submit,
    reset: () => setFailure(null),
  }
}

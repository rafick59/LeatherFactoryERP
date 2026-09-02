import { useId, useState } from 'react'
import type { FormEvent, InputHTMLAttributes, ReactNode, SelectHTMLAttributes } from 'react'
import { Icon } from './Icon'

/**
 * Système de formulaires de l'ERP.
 *
 * Un formulaire se compose de sections titrées ; les actions vivent dans un pied
 * collant. Les erreurs de validation renvoyées par l'API se posent sous le champ
 * fautif, et seules les erreurs sans champ identifié remontent en bandeau.
 */

export function Form({ onSubmit, bleed = false, children }: {
  onSubmit: (event: FormEvent<HTMLFormElement>) => void
  /** Compense le rembourrage du tiroir ou de la fenêtre modale qui contient le formulaire. */
  bleed?: boolean
  children: ReactNode
}) {
  return <form className={bleed ? 'form form-bleed' : 'form'} onSubmit={onSubmit} noValidate={false}>{children}</form>
}

export function FormSection({ title, description, aside, children }: {
  title?: string; description?: string; aside?: ReactNode; children: ReactNode
}) {
  return (
    <section className="form-section">
      {(title || aside) && (
        <header className="form-section-head">
          <div>
            {title && <h3>{title}</h3>}
            {description && <p>{description}</p>}
          </div>
          {aside}
        </header>
      )}
      {children}
    </section>
  )
}

export function FormGrid({ cols = 2, children }: { cols?: 1 | 2 | 3 | 4; children: ReactNode }) {
  return <div className={`form-grid cols-${cols}`}>{children}</div>
}

export function FormFooter({ children, note }: { children: ReactNode; note?: ReactNode }) {
  return (
    <footer className="form-footer">
      {note && <span className="form-footer-note">{note}</span>}
      <div className="inline-actions">{children}</div>
    </footer>
  )
}

/** Bandeau réservé aux erreurs qui ne visent aucun champ précis. */
export function FormAlert({ message }: { message: string }) {
  return (
    <p className="form-alert" role="alert">
      <Icon name="alert" size={14} />
      {message}
    </p>
  )
}

export function Field({ label, hint, error, required = false, children }: {
  label: string; hint?: string; error?: string; required?: boolean; children: ReactNode
}) {
  return (
    <label className={error ? 'field field-invalid' : 'field'}>
      <span className="field-label">
        {label}
        {required && <b className="field-required" aria-hidden="true">*</b>}
      </span>
      {children}
      {error
        ? <span className="field-error" role="alert"><Icon name="alert" size={12} />{error}</span>
        : hint ? <span className="field-hint">{hint}</span> : null}
    </label>
  )
}

/** Champ en lecture seule : une valeur imposée par le métier, pas une saisie désactivée par oubli. */
export function ReadOnlyValue({ children }: { children: ReactNode }) {
  return <span className="field-readonly">{children}</span>
}

export function Select({ children, ...props }: SelectHTMLAttributes<HTMLSelectElement>) {
  return (
    <span className="control-shell">
      <select {...props}>{children}</select>
      <span className="control-affix" aria-hidden="true"><Icon name="chevron" size={15} /></span>
    </span>
  )
}

export function PasswordInput(props: InputHTMLAttributes<HTMLInputElement>) {
  const [visible, setVisible] = useState(false)
  const id = useId()
  return (
    <span className="control-shell">
      <input {...props} id={props.id ?? id} type={visible ? 'text' : 'password'} />
      <button
        type="button"
        className="control-action"
        onClick={() => setVisible(!visible)}
        aria-label={visible ? 'Masquer le mot de passe' : 'Afficher le mot de passe'}
        aria-pressed={visible}
        tabIndex={-1}
      >
        <Icon name={visible ? 'eyeOff' : 'eye'} size={15} />
      </button>
    </span>
  )
}

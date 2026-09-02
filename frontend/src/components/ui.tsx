import { useEffect, useRef } from 'react'
import type { ReactNode } from 'react'
import { useEscapeKey } from '../lib/useEscapeKey'
import { Icon } from './Icon'
import type { IconName } from './Icon'

export function Card({ children, className = '' }: { children: ReactNode; className?: string }) {
  return <article className={`card ${className}`.trim()}>{children}</article>
}

export function CardHeader({ eyebrow, title, description, actions }: {
  eyebrow?: string; title: string; description?: string; actions?: ReactNode
}) {
  return (
    <header className="card-header">
      <div className="card-title">
        {eyebrow && <span className="eyebrow">{eyebrow}</span>}
        <h2>{title}</h2>
        {description && <p>{description}</p>}
      </div>
      {actions && <div className="inline-actions">{actions}</div>}
    </header>
  )
}

export type KpiTone = 'brand' | 'info' | 'warning' | 'violet' | 'success' | 'danger'

export function Kpi({ label, value, hint, icon, tone = 'brand', negative = false }: {
  label: string; value: string | number; hint?: string; icon: IconName; tone?: KpiTone; negative?: boolean
}) {
  return (
    <article className={`kpi tone-${tone}`}>
      <div className="kpi-head">
        <span>{label}</span>
        <div className="kpi-icon"><Icon name={icon} size={16} /></div>
      </div>
      <strong className={negative ? 'kpi-value-negative' : undefined}>{value}</strong>
      {hint && <small>{hint}</small>}
    </article>
  )
}

export function Badge({ children, tone = 'neutral' }: {
  children: ReactNode; tone?: 'neutral' | 'brand' | 'success' | 'warning' | 'danger' | 'info' | 'accent' | 'violet'
}) {
  return <span className={tone === 'neutral' ? 'badge' : `badge badge-${tone}`}>{children}</span>
}

export function EmptyState({ title = 'Aucune donnée', description }: { title?: string; description?: string }) {
  return (
    <div className="empty-state">
      <strong>{title}</strong>
      {description && <p>{description}</p>}
    </div>
  )
}

export function LoadingBlock({ rows = 3 }: { rows?: number }) {
  return (
    <div className="skeleton-card">
      {Array.from({ length: rows }, (_, index) => (
        <div key={index} className="skeleton" style={{ width: `${100 - index * 12}%` }} />
      ))}
    </div>
  )
}

export function ErrorBanner({ message, onDismiss }: { message: string; onDismiss?: () => void }) {
  return (
    <div className="banner banner-error">
      <span>{message}</span>
      {onDismiss && (
        <button type="button" className="btn btn-ghost btn-sm" onClick={onDismiss} aria-label="Fermer">
          <Icon name="close" size={14} />
        </button>
      )}
    </div>
  )
}

function Overlay({ onClose, children, className }: { onClose: () => void; children: ReactNode; className: string }) {
  const panel = useRef<HTMLDivElement>(null)
  useEscapeKey(onClose)
  // Le panneau prend le focus : Échap fonctionne même sans avoir cliqué dedans.
  useEffect(() => { panel.current?.focus() }, [])

  return (
    <div className="overlay" onClick={onClose} role="presentation">
      <div
        ref={panel} className={className} tabIndex={-1}
        onClick={event => event.stopPropagation()} role="dialog" aria-modal="true"
      >
        {children}
      </div>
    </div>
  )
}

function OverlayHead({ eyebrow, title, subtitle, onClose }: {
  eyebrow?: string; title: string; subtitle?: string; onClose: () => void
}) {
  return (
    <header className="overlay-head">
      <div className="card-title">
        {eyebrow && <span className="eyebrow">{eyebrow}</span>}
        <h2>{title}</h2>
        {subtitle && <p>{subtitle}</p>}
      </div>
      <button type="button" className="btn btn-ghost btn-icon" onClick={onClose} aria-label="Fermer">
        <Icon name="close" size={16} />
      </button>
    </header>
  )
}

export function Modal({ eyebrow, title, subtitle, size = 'lg', onClose, children }: {
  eyebrow?: string; title: string; subtitle?: string; size?: 'lg' | 'sm'; onClose: () => void; children: ReactNode
}) {
  return (
    <Overlay onClose={onClose} className={size === 'sm' ? 'modal modal-sm' : 'modal'}>
      <OverlayHead eyebrow={eyebrow} title={title} subtitle={subtitle} onClose={onClose} />
      <div className="overlay-body">{children}</div>
    </Overlay>
  )
}

export function Drawer({ eyebrow, title, subtitle, onClose, children }: {
  eyebrow?: string; title: string; subtitle?: string; onClose: () => void; children: ReactNode
}) {
  return (
    <Overlay onClose={onClose} className="drawer">
      <OverlayHead eyebrow={eyebrow} title={title} subtitle={subtitle} onClose={onClose} />
      <div className="overlay-body">{children}</div>
    </Overlay>
  )
}

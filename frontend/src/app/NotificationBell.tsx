import { useRef, useState } from 'react'
import { Icon } from '../components/Icon'
import { EmptyState } from '../components/ui'
import { formatDateTime } from '../lib/format'
import { useEscapeKey } from '../lib/useEscapeKey'
import { useOutsideClick } from '../lib/useOutsideClick'
import type { AppNotification } from '../types/domain'
import type { ScreenId } from './navigation'

export function NotificationBell({ notifications, onNavigate, onRead, onReadAll }: {
  notifications: AppNotification[]
  onNavigate: (screen: ScreenId, sheetId?: string) => void
  onRead: (id: string) => void
  onReadAll: () => void
}) {
  const [open, setOpen] = useState(false)
  const anchor = useRef<HTMLDivElement>(null)
  // La lecture vient du serveur : elle survit au rechargement de la page comme au
  // changement de poste, contrairement à un état local qui repartait de zéro.
  const unread = notifications.filter(notification => !notification.read)

  useEscapeKey(() => setOpen(false), open)
  useOutsideClick(anchor, () => setOpen(false), open)

  return (
    <div className="notification-anchor" ref={anchor}>
      <button
        type="button" className="btn btn-secondary btn-icon" onClick={() => setOpen(!open)}
        aria-expanded={open}
        aria-label={`Notifications${unread.length ? ` (${unread.length} non lues)` : ''}`}
      >
        <Icon name="bell" size={17} />
        {unread.length > 0 && <span className="notification-dot">{unread.length}</span>}
      </button>

      {open && (
        <div className="popover">
          <div className="popover-head">
            <strong>Notifications</strong>
            <button
              type="button" className="btn btn-ghost btn-sm"
              onClick={onReadAll} disabled={unread.length === 0}
            >
              Tout marquer lu
            </button>
          </div>
          {notifications.length === 0 ? (
            <EmptyState title="Rien à signaler" description="Les alertes de stock et les fins de traitement apparaissent ici." />
          ) : notifications.map(notification => (
            <button
              key={notification.id}
              type="button"
              className={notification.read ? 'notification-item' : 'notification-item unread'}
              onClick={() => {
                onRead(notification.id)
                setOpen(false)
                // Une fiche à compléter ramène directement sur l'atelier, sur la bonne fiche.
                if (notification.destination === 'TREATMENT_SHEET') {
                  onNavigate('production', notification.targetId ?? undefined)
                } else {
                  onNavigate(notification.destination === 'CHEMICALS' ? 'stocks' : 'lots')
                }
              }}
            >
              <span className={notification.severity === 'WARNING' ? 'notification-mark warning' : 'notification-mark'}>
                <Icon name={notification.severity === 'WARNING' ? 'alert' : 'info'} size={13} />
              </span>
              <span>
                <strong>{notification.title}</strong>
                <small>{notification.message}</small>
                {notification.occurredAt && <time>{formatDateTime(notification.occurredAt)}</time>}
              </span>
            </button>
          ))}
        </div>
      )}
    </div>
  )
}

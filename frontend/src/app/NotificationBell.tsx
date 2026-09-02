import { useState } from 'react'
import { Icon } from '../components/Icon'
import { EmptyState } from '../components/ui'
import { formatDateTime } from '../lib/format'
import { useEscapeKey } from '../lib/useEscapeKey'
import type { AppNotification } from '../types/domain'
import type { ScreenId } from './navigation'

export function NotificationBell({ notifications, onNavigate }: {
  notifications: AppNotification[]
  onNavigate: (screen: ScreenId, sheetId?: string) => void
}) {
  const [open, setOpen] = useState(false)
  const [read, setRead] = useState<Set<string>>(new Set())
  const unread = notifications.filter(notification => !read.has(notification.id))
  useEscapeKey(() => setOpen(false), open)

  const markRead = (id: string) => setRead(current => new Set([...current, id]))

  return (
    <div className="notification-anchor">
      <button
        type="button" className="btn btn-secondary btn-icon" onClick={() => setOpen(!open)}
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
              onClick={() => setRead(new Set(notifications.map(notification => notification.id)))}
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
              className={read.has(notification.id) ? 'notification-item' : 'notification-item unread'}
              onClick={() => {
                markRead(notification.id)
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

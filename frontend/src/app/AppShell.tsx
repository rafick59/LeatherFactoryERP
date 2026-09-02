import { Fragment, useMemo, useState } from 'react'
import { BrandMark } from '../components/BrandMark'
import { Icon } from '../components/Icon'
import { ErrorBanner } from '../components/ui'
import { initials } from '../lib/format'
import { ProfileDrawer } from '../features/auth/ProfileDrawer'
import { AccountingPage } from '../features/accounting/AccountingPage'
import { DashboardPage } from '../features/dashboard/DashboardPage'
import { BatchingPage } from '../features/batching/BatchingPage'
import { LotsPage } from '../features/lots/LotsPage'
import { ProductionPage } from '../features/production/ProductionPage'
import { PurchasesPage } from '../features/purchases/PurchasesPage'
import { SalesPage } from '../features/sales/SalesPage'
import { StocksPage } from '../features/stocks/StocksPage'
import { UsersPage } from '../features/users/UsersPage'
import { NotificationBell } from './NotificationBell'
import { ThemeToggle } from './ThemeToggle'
import { useSession } from './SessionContext'
import { useWorkspace } from './WorkspaceContext'
import { visibleNavigation } from './navigation'
import type { ScreenId } from './navigation'

export interface ScreenProps { focusSheetId?: string | null; onFocusHandled?: () => void }

const SCREENS: Record<ScreenId, (props: ScreenProps) => React.JSX.Element> = {
  dashboard: DashboardPage,
  lots: LotsPage,
  batching: BatchingPage,
  production: ProductionPage,
  stocks: StocksPage,
  purchases: PurchasesPage,
  sales: SalesPage,
  accounting: AccountingPage,
  users: UsersPage,
}

export function AppShell() {
  const { user, logout } = useSession()
  const workspace = useWorkspace()
  const entries = useMemo(() => visibleNavigation(user.permissions), [user.permissions])
  const [screen, setScreen] = useState<ScreenId>(entries[0]?.id ?? 'dashboard')
  const [profileOpen, setProfileOpen] = useState(false)
  const [focusSheetId, setFocusSheetId] = useState<string | null>(null)

  const active = entries.find(entry => entry.id === screen) ?? entries[0]
  const Screen = active ? SCREENS[active.id] : null
  const groups = [...new Set(entries.map(entry => entry.group))]

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="brand">
          <BrandMark size={38} />
          <div className="brand-name">
            <span className="eyebrow">LeatherFactory ERP</span>
            <strong>Mégisserie North Africa</strong>
          </div>
        </div>

        {/* Les intitulés de groupe et les entrées sont frères : la barre mobile répartit
            alors les boutons eux-mêmes, sans conteneur intermédiaire. */}
        <nav className="sidebar-nav">
          {groups.map(group => (
            <Fragment key={group}>
              <span className="eyebrow nav-group-label">{group}</span>
              {entries.filter(entry => entry.group === group).map(entry => (
                <button
                  key={entry.id}
                  type="button"
                  className={entry.id === active?.id ? 'nav-item active' : 'nav-item'}
                  onClick={() => setScreen(entry.id)}
                  title={entry.label}
                >
                  <Icon name={entry.icon} />
                  <span className="nav-label">{entry.label}</span>
                </button>
              ))}
            </Fragment>
          ))}
        </nav>

        <div className="sidebar-footer session-line">
          <span className="eyebrow">Session</span>
          <small>{user.roleLabel}</small>
        </div>
      </aside>

      <div className="main-column">
        <header className="topbar">
          <div className="topbar-title">
            <span className="eyebrow">{active?.group ?? 'Pilotage'}</span>
            <h1>{active?.title ?? 'Tableau de bord'}</h1>
          </div>
          <div className="topbar-actions">
            <button
              type="button" className="btn btn-secondary btn-icon"
              onClick={() => void workspace.reload()} aria-label="Actualiser les données"
            >
              <Icon name="refresh" size={16} />
            </button>
            <ThemeToggle />
            <NotificationBell
              notifications={workspace.notifications}
              onNavigate={(target, sheetId) => { setScreen(target); setFocusSheetId(sheetId ?? null) }}
            />
            <button type="button" className="profile-button" onClick={() => setProfileOpen(true)}>
              <span className="avatar">{initials(user.fullName)}</span>
              <span className="profile-identity">
                <strong>{user.fullName}</strong>
                <span>{user.roleLabel}</span>
              </span>
            </button>
            <button
              type="button" className="btn btn-ghost btn-icon"
              onClick={() => void logout()} aria-label="Déconnexion" title="Déconnexion"
            >
              <Icon name="logout" size={17} />
            </button>
          </div>
        </header>

        <main className="page">
          {active && <p className="muted" style={{ fontSize: 13 }}>{active.description}</p>}
          {workspace.error && <ErrorBanner message={workspace.error} />}
          {Screen && <Screen focusSheetId={focusSheetId} onFocusHandled={() => setFocusSheetId(null)} />}
        </main>
      </div>

      {profileOpen && <ProfileDrawer onClose={() => setProfileOpen(false)} />}
    </div>
  )
}

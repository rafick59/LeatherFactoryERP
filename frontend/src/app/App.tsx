import { useEffect, useState } from 'react'
import { erpApi } from '../lib/api'
import type { User } from '../types/domain'
import { LoginPage } from '../features/auth/LoginPage'
import { AppShell } from './AppShell'
import { SessionProvider } from './SessionContext'
import { ToastProvider } from './ToastContext'
import { WorkspaceProvider } from './WorkspaceContext'

export function App() {
  const [user, setUser] = useState<User | null>(null)
  const [checking, setChecking] = useState(true)

  useEffect(() => {
    erpApi.me()
      .then(response => setUser(response.user))
      .catch(() => setUser(null))
      .finally(() => setChecking(false))
  }, [])

  if (checking) {
    return (
      <div className="splash">
        <div className="spinner" />
        <span>Vérification de la session…</span>
      </div>
    )
  }

  if (!user) return <LoginPage onSignedIn={setUser} />

  return (
    <ToastProvider>
      <SessionProvider user={user} onSignedOut={() => setUser(null)}>
        <WorkspaceProvider>
          <AppShell />
        </WorkspaceProvider>
      </SessionProvider>
    </ToastProvider>
  )
}

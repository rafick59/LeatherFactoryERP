import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import type { ReactNode } from 'react'
import { erpApi } from '../lib/api'
import type { Permission, User } from '../types/domain'

interface SessionValue {
  user: User
  can: (permission: Permission) => boolean
  setUser: (user: User) => void
  logout: () => Promise<void>
}

const SessionContext = createContext<SessionValue | null>(null)

export function useSession() {
  const value = useContext(SessionContext)
  if (!value) throw new Error('useSession doit être utilisé dans un SessionProvider.')
  return value
}

export function SessionProvider({ user: initialUser, onSignedOut, children }: {
  user: User; onSignedOut: () => void; children: ReactNode
}) {
  const [user, setUser] = useState(initialUser)
  useEffect(() => setUser(initialUser), [initialUser])

  const logout = useCallback(async () => {
    await erpApi.logout().catch(() => undefined)
    onSignedOut()
  }, [onSignedOut])

  const value = useMemo<SessionValue>(() => ({
    user,
    can: permission => user.permissions.includes(permission),
    setUser,
    logout,
  }), [user, logout])

  return <SessionContext.Provider value={value}>{children}</SessionContext.Provider>
}

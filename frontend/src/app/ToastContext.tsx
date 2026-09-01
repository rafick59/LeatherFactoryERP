import { createContext, useCallback, useContext, useMemo, useState } from 'react'
import type { ReactNode } from 'react'
import { Icon } from '../components/Icon'

interface Toast { id: number; message: string; tone: 'success' | 'error' }

const ToastContext = createContext<{ notify: (message: string, tone?: Toast['tone']) => void } | null>(null)

export function useToast() {
  const value = useContext(ToastContext)
  if (!value) throw new Error('useToast doit être utilisé dans un ToastProvider.')
  return value
}

export function ToastProvider({ children }: { children: ReactNode }) {
  const [toasts, setToasts] = useState<Toast[]>([])

  const notify = useCallback((message: string, tone: Toast['tone'] = 'success') => {
    const id = Date.now() + Math.random()
    setToasts(current => [...current, { id, message, tone }])
    setTimeout(() => setToasts(current => current.filter(toast => toast.id !== id)), 4000)
  }, [])

  const value = useMemo(() => ({ notify }), [notify])

  return (
    <ToastContext.Provider value={value}>
      {children}
      {toasts.length > 0 && (
        <div className="toast-stack" role="status" aria-live="polite">
          {toasts.map(toast => (
            <div key={toast.id} className={toast.tone === 'error' ? 'toast toast-error' : 'toast'}>
              <Icon name={toast.tone === 'error' ? 'alert' : 'check'} size={16} />
              <span>{toast.message}</span>
            </div>
          ))}
        </div>
      )}
    </ToastContext.Provider>
  )
}

import { useState } from 'react'
import type { FormEvent } from 'react'
import { Icon } from '../../components/Icon'
import { erpApi } from '../../lib/api'
import type { User } from '../../types/domain'

export function LoginPage({ onSignedIn }: { onSignedIn: (user: User) => void }) {
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    setBusy(true)
    setError('')
    try {
      const response = await erpApi.login(username, password)
      onSignedIn(response.user)
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Connexion impossible.')
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="login-page">
      <form className="login-card" onSubmit={submit}>
        <div className="brand-mark"><Icon name="lots" size={22} /></div>
        <div className="login-head">
          <span className="eyebrow">ERP tannerie</span>
          <h1>LeatherFactoryERP</h1>
          <p>Connectez-vous pour accéder à votre espace de travail.</p>
        </div>
        <label className="field">
          <span>Nom utilisateur</span>
          <input
            value={username} autoFocus autoComplete="username" required
            onChange={event => { setUsername(event.target.value); setError('') }}
          />
        </label>
        <label className="field">
          <span>Mot de passe</span>
          <input
            type="password" value={password} autoComplete="current-password" required
            onChange={event => { setPassword(event.target.value); setError('') }}
          />
        </label>
        {error && <p className="form-error">{error}</p>}
        <button className="btn btn-primary" disabled={busy}>{busy ? 'Connexion…' : 'Se connecter'}</button>
      </form>
    </div>
  )
}

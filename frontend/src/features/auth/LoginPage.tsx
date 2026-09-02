import { useState } from 'react'
import { BrandMark } from '../../components/BrandMark'
import { Field, Form, FormAlert, FormSection, PasswordInput } from '../../components/form'
import { erpApi } from '../../lib/api'
import { useSubmit } from '../../lib/useSubmit'
import type { User } from '../../types/domain'

export function LoginPage({ onSignedIn }: { onSignedIn: (user: User) => void }) {
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')

  const { busy, formError, submit, reset } = useSubmit(async () => {
    const response = await erpApi.login(username, password)
    onSignedIn(response.user)
  }, 'Connexion impossible.')

  return (
    <div className="login-page">
      <div className="login-card">
        <div className="login-head">
          <BrandMark size={48} />
          <span className="eyebrow">LeatherFactory ERP</span>
          <h1>Mégisserie North Africa</h1>
          <p>Connectez-vous pour accéder à votre espace de travail.</p>
        </div>

        <Form onSubmit={submit}>
          <FormSection>
            <Field label="Nom utilisateur" required>
              <input
                value={username} autoFocus autoComplete="username" required
                onChange={event => { setUsername(event.target.value); reset() }}
              />
            </Field>
            <Field label="Mot de passe" required>
              <PasswordInput
                value={password} autoComplete="current-password" required
                onChange={event => { setPassword(event.target.value); reset() }}
              />
            </Field>
            {formError && <FormAlert message={formError} />}
            <button className="btn btn-primary btn-block" disabled={busy}>
              {busy ? 'Connexion…' : 'Se connecter'}
            </button>
          </FormSection>
        </Form>
      </div>
    </div>
  )
}

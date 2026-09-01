import { useState } from 'react'
import type { FormEvent } from 'react'
import { Badge, Drawer, Field } from '../../components/ui'
import { useSession } from '../../app/SessionContext'
import { useToast } from '../../app/ToastContext'
import { erpApi } from '../../lib/api'
import { PERMISSION_LABELS } from '../../types/domain'

export function ProfileDrawer({ onClose }: { onClose: () => void }) {
  const { user, setUser } = useSession()
  const { notify } = useToast()
  const [address, setAddress] = useState(user.adresse)
  const [phone, setPhone] = useState(user.telephone)
  const [currentPassword, setCurrentPassword] = useState('')
  const [newPassword, setNewPassword] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  const saveContact = async (event: FormEvent) => {
    event.preventDefault()
    setBusy(true)
    setError('')
    try {
      setUser(await erpApi.updateProfile({ address, phone }))
      notify('Profil mis à jour.')
      onClose()
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Échec de la mise à jour.')
    } finally {
      setBusy(false)
    }
  }

  const savePassword = async (event: FormEvent) => {
    event.preventDefault()
    setBusy(true)
    setError('')
    try {
      await erpApi.changeOwnPassword({ currentPassword, newPassword })
      setCurrentPassword('')
      setNewPassword('')
      notify('Mot de passe modifié.')
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Échec du changement de mot de passe.')
    } finally {
      setBusy(false)
    }
  }

  return (
    <Drawer eyebrow="Mon profil" title={user.fullName} subtitle={`${user.username} · ${user.roleLabel}`} onClose={onClose}>
      <dl className="readonly-grid">
        <dt>Rôle</dt><dd>{user.roleLabel}</dd>
        <dt>CIN</dt><dd>{user.cin || '—'}</dd>
      </dl>

      <div>
        <span className="eyebrow" style={{ marginBottom: 8 }}>Droits accordés</span>
        <div className="inline-actions">
          {user.permissions.map(permission => (
            <Badge key={permission} tone="brand">{PERMISSION_LABELS[permission]}</Badge>
          ))}
        </div>
      </div>

      <form className="form" onSubmit={saveContact}>
        <Field label="Adresse">
          <input value={address} onChange={event => setAddress(event.target.value)} />
        </Field>
        <Field label="Téléphone" hint="8 chiffres, commençant par 2, 4, 5, 7 ou 9.">
          <input
            required inputMode="numeric" maxLength={8} pattern="[24579][0-9]{7}" value={phone}
            onChange={event => setPhone(event.target.value.replace(/\D/g, '').slice(0, 8))}
          />
        </Field>
        <div className="form-actions">
          <button className="btn btn-primary" disabled={busy}>Enregistrer les coordonnées</button>
        </div>
      </form>

      <div className="divider" />

      <form className="form" onSubmit={savePassword}>
        <Field label="Mot de passe actuel">
          <input
            type="password" autoComplete="current-password" required value={currentPassword}
            onChange={event => setCurrentPassword(event.target.value)}
          />
        </Field>
        <Field label="Nouveau mot de passe" hint="6 caractères minimum.">
          <input
            type="password" autoComplete="new-password" required minLength={6} value={newPassword}
            onChange={event => setNewPassword(event.target.value)}
          />
        </Field>
        {error && <p className="form-error">{error}</p>}
        <div className="form-actions">
          <button className="btn btn-secondary" disabled={busy}>Changer le mot de passe</button>
        </div>
      </form>
    </Drawer>
  )
}

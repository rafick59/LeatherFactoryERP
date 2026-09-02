import { useState } from 'react'
import { Badge, Drawer } from '../../components/ui'
import { Field, Form, FormAlert, FormFooter, FormSection, PasswordInput } from '../../components/form'
import { useSession } from '../../app/SessionContext'
import { useToast } from '../../app/ToastContext'
import { erpApi } from '../../lib/api'
import { useSubmit } from '../../lib/useSubmit'
import { PERMISSION_LABELS } from '../../types/domain'

export function ProfileDrawer({ onClose }: { onClose: () => void }) {
  const { user, setUser } = useSession()
  const { notify } = useToast()
  const [address, setAddress] = useState(user.adresse)
  const [phone, setPhone] = useState(user.telephone)
  const [currentPassword, setCurrentPassword] = useState('')
  const [newPassword, setNewPassword] = useState('')

  const contact = useSubmit(async () => {
    setUser(await erpApi.updateProfile({ address, phone }))
    notify('Profil mis à jour.')
    onClose()
  }, 'Échec de la mise à jour.')

  const credentials = useSubmit(async () => {
    await erpApi.changeOwnPassword({ currentPassword, newPassword })
    setCurrentPassword('')
    setNewPassword('')
    notify('Mot de passe modifié.')
  }, 'Échec du changement de mot de passe.')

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

      <Form onSubmit={contact.submit}>
        <FormSection title="Coordonnées" description="Le nom, l’identifiant et la CIN sont fixés par l’administrateur.">
          <Field label="Adresse" error={contact.errorFor('address')}>
            <input value={address} onChange={event => setAddress(event.target.value)} />
          </Field>
          <Field
            label="Téléphone" required error={contact.errorFor('phone')}
            hint="8 chiffres, commençant par 2, 4, 5, 7 ou 9."
          >
            <input
              required inputMode="numeric" maxLength={8} pattern="[24579][0-9]{7}" value={phone}
              onChange={event => setPhone(event.target.value.replace(/\D/g, '').slice(0, 8))}
            />
          </Field>
        </FormSection>
        {contact.formError && <FormAlert message={contact.formError} />}
        <FormFooter>
          <button className="btn btn-primary" disabled={contact.busy}>
            {contact.busy ? 'Enregistrement…' : 'Enregistrer'}
          </button>
        </FormFooter>
      </Form>

      <Form onSubmit={credentials.submit}>
        <FormSection title="Mot de passe" description="Saisissez votre mot de passe actuel pour en définir un nouveau.">
          <Field label="Mot de passe actuel" required error={credentials.errorFor('currentPassword')}>
            <PasswordInput
              autoComplete="current-password" required value={currentPassword}
              onChange={event => setCurrentPassword(event.target.value)}
            />
          </Field>
          <Field
            label="Nouveau mot de passe" required error={credentials.errorFor('newPassword')}
            hint="6 caractères minimum."
          >
            <PasswordInput
              autoComplete="new-password" required minLength={6} value={newPassword}
              onChange={event => setNewPassword(event.target.value)}
            />
          </Field>
        </FormSection>
        {credentials.formError && <FormAlert message={credentials.formError} />}
        <FormFooter>
          <button className="btn btn-secondary" disabled={credentials.busy}>
            {credentials.busy ? 'Modification…' : 'Changer le mot de passe'}
          </button>
        </FormFooter>
      </Form>
    </Drawer>
  )
}

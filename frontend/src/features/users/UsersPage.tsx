import { useState } from 'react'
import type { FormEvent } from 'react'
import { Badge, Card, CardHeader, Drawer, EmptyState, Field, LoadingBlock } from '../../components/ui'
import { useSession } from '../../app/SessionContext'
import { useToast } from '../../app/ToastContext'
import { erpApi } from '../../lib/api'
import { useResource } from '../../lib/useResource'
import {
  PERMISSION_LABELS, USER_ROLES, USER_ROLE_DESCRIPTIONS, USER_ROLE_LABELS,
} from '../../types/domain'
import type { Role, User, UserRole } from '../../types/domain'

const emptyDraft = () => ({
  username: '', fullName: '', password: '', role: 'RESPONSABLE_PRODUCTION' as UserRole,
  cin: '', address: '', phone: '', active: true,
})

export function UsersPage() {
  const { user: currentUser, setUser } = useSession()
  const { notify } = useToast()
  const users = useResource<User[]>(() => erpApi.users())
  const roles = useResource<Role[]>(() => erpApi.roles())

  const [draft, setDraft] = useState(emptyDraft)
  const [createError, setCreateError] = useState('')
  const [creating, setCreating] = useState(false)
  const [edited, setEdited] = useState<User | null>(null)

  const create = async (event: FormEvent) => {
    event.preventDefault()
    setCreating(true)
    setCreateError('')
    try {
      await erpApi.createUser({ ...draft, cin: draft.cin.trim(), phone: draft.phone.trim() })
      setDraft(emptyDraft())
      await users.reload()
      notify('Utilisateur créé.')
    } catch (cause) {
      setCreateError(cause instanceof Error ? cause.message : 'Échec de la création.')
    } finally {
      setCreating(false)
    }
  }

  return (
    <>
      <Card>
        <CardHeader
          eyebrow="Droits" title="Rôles de l’ERP"
          description="Les permissions ci-dessous sont appliquées par le serveur, pas seulement masquées dans l’interface."
        />
        <div className="card-body">
          {roles.loading ? <LoadingBlock /> : (
            <div className="grid-3">
              {(roles.data ?? []).map(role => (
                <div key={role.id} className="fieldset" style={{ background: 'var(--surface-muted)' }}>
                  <div className="fieldset-head">
                    <div>
                      <strong>{role.label}</strong>
                      <p>{USER_ROLE_DESCRIPTIONS[role.id]}</p>
                    </div>
                  </div>
                  <div className="inline-actions">
                    {role.permissions.map(permission => (
                      <Badge key={permission} tone="brand">{PERMISSION_LABELS[permission]}</Badge>
                    ))}
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </Card>

      <Card>
        <CardHeader eyebrow="Administration" title="Créer un utilisateur" />
        <form className="form card-body" onSubmit={create}>
          <div className="field-row">
            <Field label="Nom utilisateur">
              <input required value={draft.username} onChange={event => setDraft({ ...draft, username: event.target.value })} />
            </Field>
            <Field label="Nom complet">
              <input required value={draft.fullName} onChange={event => setDraft({ ...draft, fullName: event.target.value })} />
            </Field>
          </div>
          <div className="field-row">
            <Field label="Mot de passe" hint="6 caractères minimum.">
              <input
                required minLength={6} type="password" autoComplete="new-password" value={draft.password}
                onChange={event => setDraft({ ...draft, password: event.target.value })}
              />
            </Field>
            <Field label="Rôle" hint={USER_ROLE_DESCRIPTIONS[draft.role]}>
              <select value={draft.role} onChange={event => setDraft({ ...draft, role: event.target.value as UserRole })}>
                {USER_ROLES.map(role => <option key={role} value={role}>{USER_ROLE_LABELS[role]}</option>)}
              </select>
            </Field>
          </div>
          <div className="field-row">
            <Field label="CIN" hint="8 chiffres, commençant par 0 ou 1.">
              <input
                required inputMode="numeric" maxLength={8} pattern="[01][0-9]{7}" value={draft.cin}
                onChange={event => setDraft({ ...draft, cin: event.target.value.replace(/\D/g, '').slice(0, 8) })}
              />
            </Field>
            <Field label="Téléphone" hint="8 chiffres, commençant par 2, 4, 5, 7 ou 9.">
              <input
                required inputMode="numeric" maxLength={8} pattern="[24579][0-9]{7}" value={draft.phone}
                onChange={event => setDraft({ ...draft, phone: event.target.value.replace(/\D/g, '').slice(0, 8) })}
              />
            </Field>
          </div>
          <div className="field-row">
            <Field label="Adresse">
              <input value={draft.address} onChange={event => setDraft({ ...draft, address: event.target.value })} />
            </Field>
            <Field label="Compte actif">
              <select
                value={String(draft.active)}
                onChange={event => setDraft({ ...draft, active: event.target.value === 'true' })}
              >
                <option value="true">Actif</option>
                <option value="false">Inactif</option>
              </select>
            </Field>
          </div>
          {createError && <p className="form-error">{createError}</p>}
          <div className="form-actions">
            <button className="btn btn-primary" disabled={creating}>{creating ? 'Création…' : 'Créer le compte'}</button>
          </div>
        </form>
      </Card>

      <Card>
        <CardHeader
          eyebrow="Comptes" title="Utilisateurs"
          actions={<button type="button" className="btn btn-secondary btn-sm" onClick={() => void users.reload()}>Actualiser</button>}
        />
        {users.loading ? <LoadingBlock rows={4} /> : !users.data?.length ? <EmptyState /> : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr><th>Utilisateur</th><th>Rôle</th><th>Téléphone</th><th>État</th><th /></tr>
              </thead>
              <tbody>
                {users.data.map(item => (
                  <tr key={item.id}>
                    <td>
                      <strong>{item.fullName}</strong>
                      <div className="muted" style={{ fontSize: 11 }}>{item.username} · CIN {item.cin}</div>
                    </td>
                    <td>{item.roleLabel}</td>
                    <td>{item.telephone}</td>
                    <td><Badge tone={item.actif ? 'success' : 'warning'}>{item.actif ? 'Actif' : 'Inactif'}</Badge></td>
                    <td>
                      <button type="button" className="btn btn-secondary btn-sm" onClick={() => setEdited(item)}>
                        Modifier
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </Card>

      {edited && (
        <EditUserDrawer
          user={edited}
          onClose={() => setEdited(null)}
          onSaved={async updated => {
            if (updated.id === currentUser.id) setUser(updated)
            await users.reload()
            notify('Utilisateur mis à jour.')
            setEdited(null)
          }}
        />
      )}
    </>
  )
}

function EditUserDrawer({ user, onClose, onSaved }: {
  user: User; onClose: () => void; onSaved: (updated: User) => Promise<void>
}) {
  const [address, setAddress] = useState(user.adresse)
  const [phone, setPhone] = useState(user.telephone)
  const [role, setRole] = useState<UserRole>(user.role)
  const [active, setActive] = useState(user.actif)
  const [password, setPassword] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  const save = async (event: FormEvent) => {
    event.preventDefault()
    setBusy(true)
    setError('')
    try {
      const updated = await erpApi.updateUser(user.id, { address, phone, role, active })
      if (password) await erpApi.resetUserPassword(user.id, password)
      await onSaved(updated)
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Échec de la modification.')
    } finally {
      setBusy(false)
    }
  }

  return (
    <Drawer
      eyebrow="Utilisateur" title={user.fullName} subtitle={`${user.username} · ${user.roleLabel}`} onClose={onClose}
    >
      <form className="form" onSubmit={save}>
        <Field label="Rôle" hint={USER_ROLE_DESCRIPTIONS[role]}>
          <select value={role} onChange={event => setRole(event.target.value as UserRole)}>
            {USER_ROLES.map(item => <option key={item} value={item}>{USER_ROLE_LABELS[item]}</option>)}
          </select>
        </Field>
        <Field label="Adresse">
          <input value={address} onChange={event => setAddress(event.target.value)} />
        </Field>
        <Field label="Téléphone" hint="8 chiffres, commençant par 2, 4, 5, 7 ou 9.">
          <input
            required inputMode="numeric" maxLength={8} pattern="[24579][0-9]{7}" value={phone}
            onChange={event => setPhone(event.target.value.replace(/\D/g, '').slice(0, 8))}
          />
        </Field>
        <Field label="Compte actif">
          <select value={String(active)} onChange={event => setActive(event.target.value === 'true')}>
            <option value="true">Actif</option>
            <option value="false">Inactif</option>
          </select>
        </Field>
        <Field label="Réinitialiser le mot de passe" hint="Laisser vide pour conserver le mot de passe actuel.">
          <input
            type="password" autoComplete="new-password" minLength={6} value={password}
            onChange={event => setPassword(event.target.value)}
          />
        </Field>
        <dl className="readonly-grid">
          <dt>CIN</dt><dd>{user.cin}</dd>
          <dt>Identifiant</dt><dd>{user.username}</dd>
        </dl>
        {error && <p className="form-error">{error}</p>}
        <div className="form-actions">
          <button type="button" className="btn btn-secondary" onClick={onClose}>Annuler</button>
          <button className="btn btn-primary" disabled={busy}>{busy ? 'Enregistrement…' : 'Enregistrer'}</button>
        </div>
      </form>
    </Drawer>
  )
}

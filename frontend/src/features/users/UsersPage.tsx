import { useState } from 'react'
import { Badge, Card, CardHeader, Drawer, EmptyState, LoadingBlock } from '../../components/ui'
import {
  Field, Form, FormAlert, FormFooter, FormGrid, FormSection, PasswordInput, Select,
} from '../../components/form'
import { useSession } from '../../app/SessionContext'
import { useToast } from '../../app/ToastContext'
import { erpApi } from '../../lib/api'
import { useResource } from '../../lib/useResource'
import { useSubmit } from '../../lib/useSubmit'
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
  const [edited, setEdited] = useState<User | null>(null)

  const { busy, formError, errorFor, submit } = useSubmit(async () => {
    await erpApi.createUser({ ...draft, cin: draft.cin.trim(), phone: draft.phone.trim() })
    setDraft(emptyDraft())
    await users.reload()
    notify('Utilisateur créé.')
  }, 'Échec de la création.')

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
                <div key={role.id} className="role-card">
                  <div>
                    <strong>{role.label}</strong>
                    <p>{USER_ROLE_DESCRIPTIONS[role.id]}</p>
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
        <Form onSubmit={submit}>
          <FormSection title="Identité" description="Le nom utilisateur et la CIN ne pourront plus être modifiés ensuite.">
            <FormGrid>
              <Field label="Nom utilisateur" required error={errorFor('username')}>
                <input required value={draft.username} onChange={event => setDraft({ ...draft, username: event.target.value })} />
              </Field>
              <Field label="Nom complet" required error={errorFor('fullName')}>
                <input required value={draft.fullName} onChange={event => setDraft({ ...draft, fullName: event.target.value })} />
              </Field>
              <Field label="CIN" required error={errorFor('cin')} hint="8 chiffres, commençant par 0 ou 1.">
                <input
                  required inputMode="numeric" maxLength={8} pattern="[01][0-9]{7}" value={draft.cin}
                  onChange={event => setDraft({ ...draft, cin: event.target.value.replace(/\D/g, '').slice(0, 8) })}
                />
              </Field>
              <Field label="Téléphone" required error={errorFor('phone')} hint="8 chiffres, commençant par 2, 4, 5, 7 ou 9.">
                <input
                  required inputMode="numeric" maxLength={8} pattern="[24579][0-9]{7}" value={draft.phone}
                  onChange={event => setDraft({ ...draft, phone: event.target.value.replace(/\D/g, '').slice(0, 8) })}
                />
              </Field>
            </FormGrid>
            <Field label="Adresse" error={errorFor('address')}>
              <input value={draft.address} onChange={event => setDraft({ ...draft, address: event.target.value })} />
            </Field>
          </FormSection>

          <FormSection title="Accès" description={USER_ROLE_DESCRIPTIONS[draft.role]}>
            <FormGrid cols={3}>
              <Field label="Rôle" required error={errorFor('role')}>
                <Select value={draft.role} onChange={event => setDraft({ ...draft, role: event.target.value as UserRole })}>
                  {USER_ROLES.map(role => <option key={role} value={role}>{USER_ROLE_LABELS[role]}</option>)}
                </Select>
              </Field>
              <Field label="Mot de passe" required error={errorFor('password')} hint="6 caractères minimum.">
                <PasswordInput
                  required minLength={6} autoComplete="new-password" value={draft.password}
                  onChange={event => setDraft({ ...draft, password: event.target.value })}
                />
              </Field>
              <Field label="État du compte">
                <Select
                  value={String(draft.active)}
                  onChange={event => setDraft({ ...draft, active: event.target.value === 'true' })}
                >
                  <option value="true">Actif</option>
                  <option value="false">Inactif</option>
                </Select>
              </Field>
            </FormGrid>
          </FormSection>

          {formError && <FormAlert message={formError} />}

          <FormFooter>
            <button className="btn btn-primary" disabled={busy}>{busy ? 'Création…' : 'Créer le compte'}</button>
          </FormFooter>
        </Form>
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

  const { busy, formError, errorFor, submit } = useSubmit(async () => {
    const updated = await erpApi.updateUser(user.id, { address, phone, role, active })
    if (password) await erpApi.resetUserPassword(user.id, password)
    await onSaved(updated)
  }, 'Échec de la modification.')

  return (
    <Drawer
      eyebrow="Utilisateur" title={user.fullName} subtitle={`${user.username} · ${user.roleLabel}`} onClose={onClose}
    >
      <Form bleed onSubmit={submit}>
        <FormSection title="Accès" description={USER_ROLE_DESCRIPTIONS[role]}>
          <Field label="Rôle" required error={errorFor('role')}>
            <Select value={role} onChange={event => setRole(event.target.value as UserRole)}>
              {USER_ROLES.map(item => <option key={item} value={item}>{USER_ROLE_LABELS[item]}</option>)}
            </Select>
          </Field>
          <Field label="État du compte">
            <Select value={String(active)} onChange={event => setActive(event.target.value === 'true')}>
              <option value="true">Actif</option>
              <option value="false">Inactif</option>
            </Select>
          </Field>
          <Field
            label="Réinitialiser le mot de passe" error={errorFor('password')}
            hint="Laisser vide pour conserver le mot de passe actuel."
          >
            <PasswordInput
              autoComplete="new-password" minLength={6} value={password}
              onChange={event => setPassword(event.target.value)}
            />
          </Field>
        </FormSection>

        <FormSection title="Coordonnées">
          <Field label="Adresse" error={errorFor('address')}>
            <input value={address} onChange={event => setAddress(event.target.value)} />
          </Field>
          <Field
            label="Téléphone" required error={errorFor('phone')}
            hint="8 chiffres, commençant par 2, 4, 5, 7 ou 9."
          >
            <input
              required inputMode="numeric" maxLength={8} pattern="[24579][0-9]{7}" value={phone}
              onChange={event => setPhone(event.target.value.replace(/\D/g, '').slice(0, 8))}
            />
          </Field>
          <dl className="readonly-grid">
            <dt>CIN</dt><dd>{user.cin}</dd>
            <dt>Identifiant</dt><dd>{user.username}</dd>
          </dl>
        </FormSection>

        {formError && <FormAlert message={formError} />}

        <FormFooter>
          <button type="button" className="btn btn-secondary" onClick={onClose}>Annuler</button>
          <button className="btn btn-primary" disabled={busy}>{busy ? 'Enregistrement…' : 'Enregistrer'}</button>
        </FormFooter>
      </Form>
    </Drawer>
  )
}

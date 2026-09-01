import { useState } from 'react'
import type { FormEvent } from 'react'
import { Card, CardHeader, EmptyState, Field, LoadingBlock } from '../../components/ui'
import { useSession } from '../../app/SessionContext'
import { useToast } from '../../app/ToastContext'
import { useWorkspace } from '../../app/WorkspaceContext'
import { erpApi } from '../../lib/api'
import { decimal, formatDate, money } from '../../lib/format'
import { useResource } from '../../lib/useResource'
import {
  HIDE_KINDS, HIDE_KIND_LABELS, PURCHASE_QUALITIES, PURCHASE_QUALITY_LABELS,
} from '../../types/domain'
import type { HideKind, PurchaseQuality, PurchaseSummary } from '../../types/domain'

export function PurchasesPage() {
  const { can } = useSession()
  const { notify } = useToast()
  const workspace = useWorkspace()
  const recent = useResource<PurchaseSummary[]>(() => erpApi.purchases())

  const [supplier, setSupplier] = useState('')
  const [kind, setKind] = useState<HideKind>(HIDE_KINDS[0])
  const [quality, setQuality] = useState<PurchaseQuality>(PURCHASE_QUALITIES[0])
  const [pieces, setPieces] = useState('0')
  const [kilograms, setKilograms] = useState('')
  const [unitPrice, setUnitPrice] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  const soldByWeight = kind === 'BOVIN'
  const canCreate = can('PURCHASES_MANAGE')

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    setBusy(true)
    setError('')
    try {
      await erpApi.createPurchase({
        supplier: supplier.trim(),
        kind,
        quality,
        pieces: soldByWeight ? 0 : Number(pieces) || 0,
        kilograms: soldByWeight ? Number(kilograms) || 0 : 0,
        unitPrice: Number(unitPrice),
      })
      setSupplier('')
      setKilograms('')
      setUnitPrice('')
      setPieces('0')
      await Promise.all([recent.reload(), workspace.reload()])
      notify('Achat enregistré, lot créé.')
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Échec de l’achat.')
    } finally {
      setBusy(false)
    }
  }

  return (
    <section className="grid-aside">
      {canCreate && (
        <Card>
          <CardHeader
            eyebrow="Approvisionnement" title="Nouvel achat"
            description="Le lot de production est créé automatiquement à la réception."
          />
          <form className="form card-body" onSubmit={submit}>
            <div className="field-row">
              <Field label="Fournisseur">
                <input required value={supplier} onChange={event => setSupplier(event.target.value)} />
              </Field>
              <Field label="Type de peau">
                <select
                  value={kind}
                  onChange={event => { setKind(event.target.value as HideKind); setQuality(PURCHASE_QUALITIES[0]) }}
                >
                  {HIDE_KINDS.map(item => <option key={item} value={item}>{HIDE_KIND_LABELS[item]}</option>)}
                </select>
              </Field>
            </div>
            <div className="field-row">
              <Field label="Qualité d’achat">
                <select value={quality} onChange={event => setQuality(event.target.value as PurchaseQuality)}>
                  {PURCHASE_QUALITIES.map(item => (
                    <option key={item} value={item}>{PURCHASE_QUALITY_LABELS[item]}</option>
                  ))}
                </select>
              </Field>
              <Field label="Unité d’achat" hint="Bovin au kilogramme, ovin et caprin à la pièce.">
                <input value={soldByWeight ? 'Kilogramme (kg)' : 'Pièce'} disabled readOnly />
              </Field>
            </div>
            <div className="field-row">
              <Field label={soldByWeight ? 'Poids reçu (kg)' : 'Nombre de pièces'}>
                <input
                  required min="0" type="number" step={soldByWeight ? '0.1' : '1'}
                  value={soldByWeight ? kilograms : pieces}
                  onChange={event => (soldByWeight ? setKilograms : setPieces)(event.target.value)}
                />
              </Field>
              <Field label={`Prix unitaire (DT/${soldByWeight ? 'kg' : 'pièce'})`}>
                <input
                  required min="0.001" step="0.001" type="number" value={unitPrice}
                  onChange={event => setUnitPrice(event.target.value)}
                />
              </Field>
            </div>
            {error && <p className="form-error">{error}</p>}
            <div className="form-actions">
              <button className="btn btn-primary" disabled={busy}>
                {busy ? 'Enregistrement…' : 'Enregistrer l’achat'}
              </button>
            </div>
          </form>
        </Card>
      )}

      <Card>
        <CardHeader
          eyebrow="Historique" title="Achats récents"
          actions={<button type="button" className="btn btn-secondary btn-sm" onClick={() => void recent.reload()}>Actualiser</button>}
        />
        <div className="card-body">
          {recent.loading && <LoadingBlock />}
          {!recent.loading && recent.data && recent.data.length === 0 && (
            <EmptyState description="Aucun achat enregistré sur la période." />
          )}
          {!recent.loading && recent.data && recent.data.length > 0 && (
            <div className="stack-list">
              {recent.data.map(purchase => (
                <div className="stack-item" key={purchase.lotId}>
                  <div className="stack-item-main">
                    <strong>{purchase.lotId}</strong>
                    <span>{purchase.supplier} · {HIDE_KIND_LABELS[purchase.kind]}</span>
                    <small>
                      {purchase.quality ? PURCHASE_QUALITY_LABELS[purchase.quality] : 'Qualité non renseignée'}
                      {' · '}{formatDate(purchase.date)}
                    </small>
                  </div>
                  <div className="stack-item-side">
                    <strong>{money(purchase.totalAmount)}</strong>
                    <span>
                      {purchase.kind === 'BOVIN'
                        ? `${decimal(purchase.kilograms)} kg`
                        : `${purchase.pieces} pièces`}
                    </span>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </Card>
    </section>
  )
}

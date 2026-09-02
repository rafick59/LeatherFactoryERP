import { useMemo, useState } from 'react'
import { Badge, Card, CardHeader, EmptyState, LoadingBlock } from '../../components/ui'
import { Field, Form, FormAlert, FormFooter, FormSection } from '../../components/form'
import { useToast } from '../../app/ToastContext'
import { useWorkspace } from '../../app/WorkspaceContext'
import { erpApi } from '../../lib/api'
import { decimal, formatDate } from '../../lib/format'
import { useResource } from '../../lib/useResource'
import { useSubmit } from '../../lib/useSubmit'
import { HIDE_KIND_LABELS, PURCHASE_QUALITY_LABELS } from '../../types/domain'
import type { HideKind, PurchaseQuality, Reception } from '../../types/domain'

/** Un lot ne regroupe que des peaux de même espèce et de même qualité d'achat. */
const groupKey = (reception: Reception) => `${reception.kind}|${reception.quality}`

export function BatchingPage() {
  const { notify } = useToast()
  const workspace = useWorkspace()
  const receptions = useResource<Reception[]>(() => erpApi.receptions())

  /** Quantité prélevée sur chaque ligne : une ligne peut n'être servie que partiellement. */
  const [taken, setTaken] = useState<Record<string, string>>({})
  const [notes, setNotes] = useState('')

  const available = useMemo(() => receptions.data ?? [], [receptions.data])
  const selectedIds = Object.keys(taken)
  const selected = available.filter(reception => selectedIds.includes(reception.lineId))
  const reference = selected[0]

  const compatible = (reception: Reception) => !reference || groupKey(reception) === groupKey(reference)

  const totals = useMemo(() => selected.reduce((acc, reception) => {
    const pieces = Number(taken[reception.lineId]) || 0
    const ratio = reception.remainingPieces === 0 ? 0 : pieces / reception.remainingPieces
    return { pieces: acc.pieces + pieces, kilograms: acc.kilograms + reception.remainingKilograms * ratio }
  }, { pieces: 0, kilograms: 0 }), [selected, taken])

  const toggle = (reception: Reception) => {
    const next = { ...taken }
    if (next[reception.lineId] !== undefined) delete next[reception.lineId]
    else if (compatible(reception)) next[reception.lineId] = String(reception.remainingPieces)
    setTaken(next)
  }

  const { busy, formError, errorFor, submit } = useSubmit(async () => {
    const lot = await erpApi.composeLot({
      allocations: selected.map(reception => ({
        lineId: reception.lineId,
        pieces: Number(taken[reception.lineId]) || 0,
        kilograms: 0,
      })),
      notes: notes.trim(),
    })
    setTaken({})
    setNotes('')
    await Promise.all([receptions.reload(), workspace.reload()])
    notify(`Lot ${lot.id} constitué.`)
  }, 'Échec de la mise en lot.')

  const groups = useMemo(() => {
    const byKey = new Map<string, Reception[]>()
    available.forEach(reception => {
      const key = groupKey(reception)
      byKey.set(key, [...(byKey.get(key) ?? []), reception])
    })
    return [...byKey.entries()]
  }, [available])

  return (
    <section className="grid-aside">
      <Card>
        <CardHeader
          eyebrow="Réceptions" title="Disponibles pour la mise en lot"
          description="Une réception peut être servie partiellement et alimenter plusieurs lots."
          actions={<button type="button" className="btn btn-secondary btn-sm" onClick={() => void receptions.reload()}>Actualiser</button>}
        />
        <div className="card-body">
          {receptions.loading && <LoadingBlock rows={4} />}
          {!receptions.loading && available.length === 0 && (
            <EmptyState
              title="Aucune réception disponible"
              description="Toutes les peaux reçues sont affectées. Les nouveaux achats apparaîtront ici."
            />
          )}
          {!receptions.loading && groups.map(([key, items]) => {
            const [kind, quality] = key.split('|') as [HideKind, PurchaseQuality]
            const blocked = Boolean(reference) && key !== groupKey(reference)
            return (
              <div key={key} className="batch-group">
                <div className="batch-group-head">
                  <strong>{HIDE_KIND_LABELS[kind]} · qualité {PURCHASE_QUALITY_LABELS[quality]}</strong>
                  {blocked
                    ? <Badge tone="warning">Autre groupe</Badge>
                    : <Badge>{items.reduce((sum, item) => sum + item.remainingPieces, 0)} peaux</Badge>}
                </div>
                <div className="stack-list">
                  {items.map(reception => {
                    const picked = taken[reception.lineId] !== undefined
                    return (
                      <div
                        key={reception.lineId}
                        className={picked ? 'batch-row selected' : 'batch-row'}
                        aria-disabled={blocked}
                      >
                        <input
                          type="checkbox" checked={picked} disabled={blocked}
                          aria-label={`Sélectionner ${reception.purchaseId}`}
                          onChange={() => toggle(reception)}
                        />
                        <span className="stack-item-main">
                          <strong>{reception.purchaseId}</strong>
                          <span>{reception.supplier}</span>
                          <small>{formatDate(reception.date)} · {reception.remainingPieces} peaux disponibles</small>
                        </span>
                        <span className="batch-take">
                          {picked ? (
                            <label className="field">
                              <input
                                type="number" min="1" max={reception.remainingPieces} step="1"
                                aria-label={`Peaux prélevées sur ${reception.purchaseId}`}
                                value={taken[reception.lineId]}
                                onChange={event => setTaken({ ...taken, [reception.lineId]: event.target.value })}
                              />
                            </label>
                          ) : (
                            <span className="stack-item-side">
                              <strong>{reception.remainingPieces}</strong>
                              {reception.remainingKilograms > 0 && <span>{decimal(reception.remainingKilograms)} kg</span>}
                            </span>
                          )}
                        </span>
                      </div>
                    )
                  })}
                </div>
              </div>
            )
          })}
        </div>
      </Card>

      <Card>
        <CardHeader eyebrow="Constitution" title="Nouveau lot" />
        <Form onSubmit={submit}>
          <FormSection title="Contenu du lot" description="Le lot devient l’unité traitée en Rivière, Routanage puis Finition.">
            {selected.length === 0 ? (
              <p className="repeat-empty">Sélectionnez au moins une réception à gauche.</p>
            ) : (
              <dl className="readonly-grid">
                <dt>Espèce</dt><dd>{HIDE_KIND_LABELS[reference.kind]}</dd>
                <dt>Qualité</dt><dd>{PURCHASE_QUALITY_LABELS[reference.quality]}</dd>
                <dt>Réceptions</dt><dd>{selected.map(item => `${item.purchaseId} (${taken[item.lineId]})`).join(', ')}</dd>
                <dt>Total peaux</dt><dd>{totals.pieces}</dd>
                {totals.kilograms > 0 && <><dt>Poids estimé</dt><dd>{decimal(totals.kilograms)} kg</dd></>}
              </dl>
            )}
            <Field label="Notes" error={errorFor('notes')} hint="Facultatif : consigne de traitement, provenance particulière.">
              <textarea rows={3} value={notes} onChange={event => setNotes(event.target.value)} />
            </Field>
          </FormSection>

          {formError && <FormAlert message={formError} />}

          <FormFooter note={selected.length > 0 ? `${selected.length} réception(s) · ${totals.pieces} peaux` : undefined}>
            <button
              type="button" className="btn btn-secondary"
              disabled={selected.length === 0} onClick={() => setTaken({})}
            >
              Vider
            </button>
            <button className="btn btn-primary" disabled={busy || selected.length === 0 || totals.pieces === 0}>
              {busy ? 'Constitution…' : 'Créer le lot'}
            </button>
          </FormFooter>
        </Form>
      </Card>
    </section>
  )
}

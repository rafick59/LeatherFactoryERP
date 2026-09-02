import { useState } from 'react'
import { Badge, Card, CardHeader, EmptyState, LoadingBlock } from '../../components/ui'
import { Field, Form, FormAlert, FormFooter, FormGrid, FormSection, ReadOnlyValue, Select } from '../../components/form'
import { Icon } from '../../components/Icon'
import { useToast } from '../../app/ToastContext'
import { useWorkspace } from '../../app/WorkspaceContext'
import { erpApi } from '../../lib/api'
import { decimal, formatDate, money } from '../../lib/format'
import { useResource } from '../../lib/useResource'
import { useSubmit } from '../../lib/useSubmit'
import {
  HIDE_KINDS, HIDE_KIND_LABELS, PURCHASE_QUALITIES, PURCHASE_QUALITY_LABELS,
} from '../../types/domain'
import type { HideKind, Purchase, PurchaseQuality } from '../../types/domain'

interface DraftLine { quality: PurchaseQuality; pieces: string; kilograms: string; unitPrice: string }

const emptyLine = (quality: PurchaseQuality): DraftLine => ({ quality, pieces: '', kilograms: '', unitPrice: '' })

export function PurchasesPage() {
  const { notify } = useToast()
  const workspace = useWorkspace()
  const recent = useResource<Purchase[]>(() => erpApi.purchases())

  const [supplier, setSupplier] = useState('')
  const [kind, setKind] = useState<HideKind>(HIDE_KINDS[0])
  const [lines, setLines] = useState<DraftLine[]>([emptyLine('PREMIER')])

  const soldByWeight = kind === 'BOVIN'
  const totalPieces = lines.reduce((sum, line) => sum + (Number(line.pieces) || 0), 0)
  const totalKilograms = lines.reduce((sum, line) => sum + (Number(line.kilograms) || 0), 0)
  const totalAmount = lines.reduce((sum, line) => {
    const quantity = soldByWeight ? Number(line.kilograms) || 0 : Number(line.pieces) || 0
    return sum + quantity * (Number(line.unitPrice) || 0)
  }, 0)

  const usedQualities = new Set(lines.map(line => line.quality))
  const freeQuality = PURCHASE_QUALITIES.find(quality => !usedQualities.has(quality))

  const updateLine = (index: number, patch: Partial<DraftLine>) =>
    setLines(lines.map((line, position) => (position === index ? { ...line, ...patch } : line)))

  const { busy, formError, errorFor, submit } = useSubmit(async () => {
    await erpApi.createPurchase({
      supplier: supplier.trim(),
      kind,
      lines: lines.map(line => ({
        quality: line.quality,
        pieces: Number(line.pieces) || 0,
        kilograms: Number(line.kilograms) || 0,
        unitPrice: Number(line.unitPrice) || 0,
      })),
    })
    setSupplier('')
    setLines([emptyLine('PREMIER')])
    await Promise.all([recent.reload(), workspace.reload()])
    notify('Réception enregistrée. Elle attend sa mise en lot.')
  }, 'Échec de l’achat.')

  return (
    <section className="grid-aside">
      <Card>
        <CardHeader eyebrow="Approvisionnement" title="Nouvelle réception" />
        <Form onSubmit={submit}>
          <FormSection title="Fournisseur" description="La réception est enregistrée seule ; l’atelier la répartira ensuite en lots.">
            <FormGrid>
              <Field label="Fournisseur" required error={errorFor('supplier')}>
                <input required value={supplier} onChange={event => setSupplier(event.target.value)} />
              </Field>
              <Field label="Type de peau" required error={errorFor('kind')}>
                <Select value={kind} onChange={event => setKind(event.target.value as HideKind)}>
                  {HIDE_KINDS.map(item => <option key={item} value={item}>{HIDE_KIND_LABELS[item]}</option>)}
                </Select>
              </Field>
            </FormGrid>
          </FormSection>

          <FormSection
            title="Répartition par qualité"
            description={soldByWeight
              ? 'Une ligne par qualité reçue. Le bovin est facturé au kilogramme.'
              : 'Une ligne par qualité reçue. L’ovin et le caprin sont facturés à la pièce, mais le poids est relevé.'}
            aside={freeQuality && (
              <button
                type="button" className="btn btn-secondary btn-sm"
                onClick={() => setLines([...lines, emptyLine(freeQuality)])}
              >
                <Icon name="plus" size={14} /> Ajouter une qualité
              </button>
            )}
          >
            {lines.map((line, index) => (
              <div className="purchase-line" key={index}>
                <FormGrid cols={4}>
                  <Field label="Qualité" required>
                    <Select
                      value={line.quality}
                      onChange={event => updateLine(index, { quality: event.target.value as PurchaseQuality })}
                    >
                      {PURCHASE_QUALITIES
                        .filter(quality => quality === line.quality || !usedQualities.has(quality))
                        .map(quality => (
                          <option key={quality} value={quality}>{PURCHASE_QUALITY_LABELS[quality]}</option>
                        ))}
                    </Select>
                  </Field>
                  <Field label="Nombre de peaux" required>
                    <input
                      required type="number" min="1" step="1" placeholder="0" value={line.pieces}
                      onChange={event => updateLine(index, { pieces: event.target.value })}
                    />
                  </Field>
                  <Field label="Poids (kg)" required>
                    <input
                      required type="number" min="0.001" step="any" placeholder="0,0" value={line.kilograms}
                      onChange={event => updateLine(index, { kilograms: event.target.value })}
                    />
                  </Field>
                  <Field label={`Prix (DT/${soldByWeight ? 'kg' : 'pièce'})`} required>
                    <input
                      required type="number" min="0.001" step="any" placeholder="0,000" value={line.unitPrice}
                      onChange={event => updateLine(index, { unitPrice: event.target.value })}
                    />
                  </Field>
                </FormGrid>
                {lines.length > 1 && (
                  <button
                    type="button" className="btn btn-ghost btn-icon purchase-line-remove"
                    aria-label="Retirer cette qualité"
                    onClick={() => setLines(lines.filter((_, position) => position !== index))}
                  >
                    <Icon name="close" size={14} />
                  </button>
                )}
              </div>
            ))}
            <FormGrid cols={3}>
              <Field label="Total peaux">
                <ReadOnlyValue>{totalPieces}</ReadOnlyValue>
              </Field>
              <Field label="Poids total">
                <ReadOnlyValue>{decimal(totalKilograms)} kg</ReadOnlyValue>
              </Field>
              <Field label="Montant total">
                <ReadOnlyValue>{money(totalAmount)}</ReadOnlyValue>
              </Field>
            </FormGrid>
          </FormSection>

          {formError && <FormAlert message={formError} />}

          <FormFooter note={`${lines.length} qualité(s) · ${totalPieces} peaux`}>
            <button className="btn btn-primary" disabled={busy}>
              {busy ? 'Enregistrement…' : 'Enregistrer la réception'}
            </button>
          </FormFooter>
        </Form>
      </Card>

      <Card>
        <CardHeader
          eyebrow="Historique" title="Réceptions récentes"
          actions={<button type="button" className="btn btn-secondary btn-sm" onClick={() => void recent.reload()}>Actualiser</button>}
        />
        <div className="card-body">
          {recent.loading && <LoadingBlock />}
          {!recent.loading && recent.data?.length === 0 && (
            <EmptyState description="Aucune réception enregistrée." />
          )}
          {!recent.loading && recent.data && recent.data.length > 0 && (
            <div className="stack-list">
              {recent.data.map(purchase => (
                <div className="stack-item" key={purchase.id} style={{ display: 'grid', gap: 8 }}>
                  <div className="inline-actions" style={{ justifyContent: 'space-between' }}>
                    <div className="stack-item-main">
                      <strong>{purchase.id}</strong>
                      <span>{purchase.supplier} · {HIDE_KIND_LABELS[purchase.kind]}</span>
                      <small>{formatDate(purchase.date)} · {purchase.totalPieces} peaux</small>
                    </div>
                    <div className="stack-item-side">
                      <strong>{money(purchase.totalAmount)}</strong>
                      {purchase.totalKilograms > 0 && <span>{decimal(purchase.totalKilograms)} kg</span>}
                    </div>
                  </div>
                  <div className="inline-actions">
                    {purchase.lines.map(line => (
                      <Badge key={line.id} tone={line.remainingPieces > 0 ? 'brand' : 'neutral'}>
                        {PURCHASE_QUALITY_LABELS[line.quality]} · {line.pieces} peaux
                        {line.remainingPieces > 0 ? ` · ${line.remainingPieces} libre(s)` : ' · en lot'}
                      </Badge>
                    ))}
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

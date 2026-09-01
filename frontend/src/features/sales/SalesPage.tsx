import { useMemo, useState } from 'react'
import type { FormEvent } from 'react'
import { Badge, Card, CardHeader, EmptyState, Field, LoadingBlock } from '../../components/ui'
import { useSession } from '../../app/SessionContext'
import { useToast } from '../../app/ToastContext'
import { useWorkspace } from '../../app/WorkspaceContext'
import { erpApi } from '../../lib/api'
import { decimal, formatDateTime, money } from '../../lib/format'
import { useResource } from '../../lib/useResource'
import { HIDE_KIND_LABELS, PRODUCT_TYPE_LABELS, SALE_UNIT_LABELS, STAGE_LABELS } from '../../types/domain'
import type { ProductInventory, Sale } from '../../types/domain'

const productKey = (product: ProductInventory) => `${product.lotId}|${product.stage}|${product.quality}`

/** Wet Blue ovin et caprin se vend à la pièce ; tout le reste au pied carré. */
const soldByPiece = (product: ProductInventory) => product.stage === 'RIVIERE' && product.hideKind !== 'BOVIN'

export function SalesPage() {
  const { can } = useSession()
  const { notify } = useToast()
  const { products, reload } = useWorkspace()
  const sales = useResource<Sale[]>(() => erpApi.sales())

  const sellable = useMemo(() => products.filter(product => product.vendable), [products])
  const [selectedKey, setSelectedKey] = useState('')
  const [client, setClient] = useState('')
  const [quantity, setQuantity] = useState('')
  const [unitPrice, setUnitPrice] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  const selected = sellable.find(product => productKey(product) === selectedKey)
  const unit = selected && soldByPiece(selected) ? 'pièce' : 'pi²'
  const stockLeft = selected ? (soldByPiece(selected) ? selected.pieces : selected.squareFeet) : 0
  const total = Number(quantity) > 0 && Number(unitPrice) > 0 ? Number(quantity) * Number(unitPrice) : 0

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    if (!selected) return
    setBusy(true)
    setError('')
    try {
      await erpApi.createSale({
        lotId: selected.lotId,
        client: client.trim(),
        stage: selected.stage,
        quality: selected.quality,
        quantity: Number(quantity),
        unitPrice: Number(unitPrice),
      })
      setClient('')
      setQuantity('')
      setUnitPrice('')
      setSelectedKey('')
      await Promise.all([sales.reload(), reload()])
      notify('Vente enregistrée.')
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Échec de la vente.')
    } finally {
      setBusy(false)
    }
  }

  return (
    <section className="grid-aside">
      {can('SALES_MANAGE') && (
        <Card>
          <CardHeader
            eyebrow="Commercial" title="Nouvelle vente"
            description="L’unité de vente est déduite du produit et de l’espèce."
          />
          <form className="form card-body" onSubmit={submit}>
            <Field label="Produit disponible">
              <select required value={selectedKey} onChange={event => setSelectedKey(event.target.value)}>
                <option value="">Choisir…</option>
                {sellable.map((product, index) => (
                  <option key={`${productKey(product)}-${index}`} value={productKey(product)}>
                    {product.lotId} · {PRODUCT_TYPE_LABELS[product.productType]} · {HIDE_KIND_LABELS[product.hideKind]}
                    {' · qualité '}{product.quality}
                  </option>
                ))}
              </select>
            </Field>

            {selected && (
              <dl className="readonly-grid">
                <dt>Unité</dt><dd>{unit}</dd>
                <dt>Disponible</dt><dd>{decimal(stockLeft)} {unit}</dd>
              </dl>
            )}

            <Field label="Client">
              <input required value={client} onChange={event => setClient(event.target.value)} />
            </Field>

            <div className="field-row">
              <Field label={`Quantité (${unit})`}>
                <input
                  required type="number" min="0.001" step={selected && soldByPiece(selected) ? '1' : '0.001'}
                  max={stockLeft || undefined} value={quantity}
                  onChange={event => setQuantity(event.target.value)}
                />
              </Field>
              <Field label={`Prix unitaire (DT/${unit})`}>
                <input
                  required type="number" min="0.001" step="0.001" value={unitPrice}
                  onChange={event => setUnitPrice(event.target.value)}
                />
              </Field>
            </div>

            {total > 0 && (
              <div className="inline-actions" style={{ justifyContent: 'flex-end' }}>
                <Badge tone="brand">Total : {money(total)}</Badge>
              </div>
            )}

            {error && <p className="form-error">{error}</p>}
            <div className="form-actions">
              <button className="btn btn-primary" disabled={busy || !selected}>
                {busy ? 'Enregistrement…' : 'Enregistrer la vente'}
              </button>
            </div>
          </form>
        </Card>
      )}

      <Card>
        <CardHeader
          eyebrow="Historique" title="Ventes"
          actions={<button type="button" className="btn btn-secondary btn-sm" onClick={() => void sales.reload()}>Actualiser</button>}
        />
        {sales.loading ? <LoadingBlock rows={4} /> : !sales.data?.length ? (
          <EmptyState description="Aucune vente enregistrée." />
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Date</th><th>Lot</th><th>Étape</th><th>Qualité</th><th>Client</th>
                  <th className="numeric">Quantité</th><th className="numeric">Total</th>
                </tr>
              </thead>
              <tbody>
                {sales.data.map(sale => (
                  <tr key={sale.id}>
                    <td>{formatDateTime(sale.saleDate)}</td>
                    <td><strong>{sale.lotId}</strong></td>
                    <td>{STAGE_LABELS[sale.stage]}</td>
                    <td><Badge tone="brand">{sale.quality}</Badge></td>
                    <td>{sale.client || '—'}</td>
                    <td className="numeric">{decimal(sale.quantity)} {SALE_UNIT_LABELS[sale.unit]}</td>
                    <td className="numeric"><strong>{money(sale.totalAmount)}</strong></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </Card>
    </section>
  )
}

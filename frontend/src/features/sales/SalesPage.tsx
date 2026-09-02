import { useMemo, useState } from 'react'
import { Badge, Card, CardHeader, EmptyState, LoadingBlock } from '../../components/ui'
import { Field, Form, FormAlert, FormFooter, FormGrid, FormSection, ReadOnlyValue, Select } from '../../components/form'
import { useSession } from '../../app/SessionContext'
import { useToast } from '../../app/ToastContext'
import { useWorkspace } from '../../app/WorkspaceContext'
import { erpApi } from '../../lib/api'
import { decimal, formatDateTime, money } from '../../lib/format'
import { useResource } from '../../lib/useResource'
import { useSubmit } from '../../lib/useSubmit'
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

  const selected = sellable.find(product => productKey(product) === selectedKey)
  const unit = selected && soldByPiece(selected) ? 'pièce' : 'pi²'
  const stockLeft = selected ? (soldByPiece(selected) ? selected.pieces : selected.squareFeet) : 0
  const total = (Number(quantity) || 0) * (Number(unitPrice) || 0)

  const { busy, formError, errorFor, submit } = useSubmit(async () => {
    if (!selected) return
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
  }, 'Échec de la vente.')

  return (
    <section className="grid-aside">
      {can('SALES_MANAGE') && (
        <Card>
          <CardHeader eyebrow="Commercial" title="Nouvelle vente" />
          <Form onSubmit={submit}>
            <FormSection title="Produit" description="L’unité de vente est déduite du produit et de l’espèce.">
              <Field label="Produit disponible" required error={errorFor('lotId')}>
                <Select required value={selectedKey} onChange={event => setSelectedKey(event.target.value)}>
                  <option value="">Choisir…</option>
                  {sellable.map((product, index) => (
                    <option key={`${productKey(product)}-${index}`} value={productKey(product)}>
                      {product.lotId} · {PRODUCT_TYPE_LABELS[product.productType]} · {HIDE_KIND_LABELS[product.hideKind]}
                      {' · qualité '}{product.quality}
                      {' — '}{product.pieces} peaux / {decimal(product.squareFeet)} pi²
                    </option>
                  ))}
                </Select>
              </Field>
              {selected && (
                <FormGrid>
                  <Field label="Unité de vente">
                    <ReadOnlyValue>{unit}</ReadOnlyValue>
                  </Field>
                  <Field
                    label="Stock disponible"
                    hint="Peaux et surface sont suivies séparément ; seule l’unité de vente est décomptée."
                  >
                    <ReadOnlyValue>
                      {selected.pieces} peaux · {decimal(selected.squareFeet)} pi²
                    </ReadOnlyValue>
                  </Field>
                </FormGrid>
              )}
            </FormSection>

            <FormSection title="Client et montant">
              <Field label="Client" required error={errorFor('client')}>
                <input required value={client} onChange={event => setClient(event.target.value)} />
              </Field>
              <FormGrid>
                <Field label={`Quantité (${unit})`} required error={errorFor('quantity')}>
                  <input
                    required type="number" min="0.001" step={selected && soldByPiece(selected) ? '1' : 'any'}
                    max={stockLeft || undefined} placeholder="0" value={quantity}
                    onChange={event => setQuantity(event.target.value)}
                  />
                </Field>
                <Field label={`Prix unitaire (DT/${unit})`} required error={errorFor('unitPrice')}>
                  <input
                    required type="number" min="0.001" step="any" placeholder="0,000" value={unitPrice}
                    onChange={event => setUnitPrice(event.target.value)}
                  />
                </Field>
              </FormGrid>
            </FormSection>

            {formError && <FormAlert message={formError} />}

            <FormFooter note={total > 0 ? `Total de la vente : ${money(total)}` : undefined}>
              <button className="btn btn-primary" disabled={busy || !selected}>
                {busy ? 'Enregistrement…' : 'Enregistrer la vente'}
              </button>
            </FormFooter>
          </Form>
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

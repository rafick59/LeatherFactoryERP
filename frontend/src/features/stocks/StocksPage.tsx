import { useState } from 'react'
import { Badge, Card, CardHeader, Drawer, EmptyState, LoadingBlock } from '../../components/ui'
import { Field, Form, FormAlert, FormFooter, FormSection, Select } from '../../components/form'
import { Icon } from '../../components/Icon'
import { useSession } from '../../app/SessionContext'
import { useToast } from '../../app/ToastContext'
import { useWorkspace } from '../../app/WorkspaceContext'
import { erpApi } from '../../lib/api'
import { decimal } from '../../lib/format'
import { useResource } from '../../lib/useResource'
import { useSubmit } from '../../lib/useSubmit'
import {
  CHEMICAL_STAGES, CHEMICAL_STAGE_LABELS, PRODUCT_TYPE_LABELS, STAGE_LABELS,
} from '../../types/domain'
import type { CatalogEntry, Chemical, ChemicalStage } from '../../types/domain'

export function StocksPage() {
  const { can } = useSession()
  const { notify } = useToast()
  const { products, chemicals, loading, reload } = useWorkspace()
  const canManage = can('STOCK_CHEMICALS_MANAGE')

  const [stageFilter, setStageFilter] = useState<ChemicalStage | 'ALL'>('ALL')
  const [catalogOpen, setCatalogOpen] = useState(false)
  const [replenished, setReplenished] = useState<Chemical | null>(null)

  const visibleChemicals = stageFilter === 'ALL'
    ? chemicals
    : chemicals.filter(chemical => chemical.stage === stageFilter)

  return (
    <>
      <Card>
        <CardHeader
          eyebrow="Produits" title="Stock produit"
          description="Wet Blue, cuir routané et cuir fini disponibles par lot, étape et qualité."
          actions={<Badge>{products.length} ligne(s)</Badge>}
        />
        {loading ? <LoadingBlock rows={4} /> : products.length === 0 ? (
          <EmptyState description="Le stock se remplit dès la première sortie de Rivière." />
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Lot</th><th>Étape</th><th>Produit</th><th>Qualité</th>
                  <th className="numeric">Pièces</th><th className="numeric">Kg</th><th className="numeric">Surface</th>
                </tr>
              </thead>
              <tbody>
                {products.map((product, index) => (
                  <tr key={`${product.lotId}-${product.stage}-${product.quality}-${index}`}>
                    <td><strong>{product.lotId}</strong></td>
                    <td>{STAGE_LABELS[product.stage]}</td>
                    <td>{PRODUCT_TYPE_LABELS[product.productType]}</td>
                    <td><Badge tone="brand">{product.quality}</Badge></td>
                    <td className="numeric">{product.pieces}</td>
                    <td className="numeric">{decimal(product.kilograms)}</td>
                    <td className="numeric">{decimal(product.squareFeet)} pi²</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </Card>

      <Card>
        <CardHeader
          eyebrow="Consommables" title="Produits chimiques"
          description="Molécules et produits utilisés dans les étapes de traitement."
          actions={canManage && (
            <button type="button" className="btn btn-primary btn-sm" onClick={() => setCatalogOpen(true)}>
              <Icon name="plus" size={14} /> Ajouter un produit
            </button>
          )}
        />
        <div className="card-body">
          <div className="chip-row">
            <button
              type="button" className={stageFilter === 'ALL' ? 'chip active' : 'chip'}
              onClick={() => setStageFilter('ALL')}
            >
              Tous ({chemicals.length})
            </button>
            {CHEMICAL_STAGES.map(stage => (
              <button
                key={stage} type="button" className={stageFilter === stage ? 'chip active' : 'chip'}
                onClick={() => setStageFilter(stage)}
              >
                {CHEMICAL_STAGE_LABELS[stage]}
              </button>
            ))}
          </div>

          {visibleChemicals.length === 0 ? (
            <EmptyState description="Aucun produit chimique pour cette étape." />
          ) : (
            <div className="stack-list">
              {visibleChemicals.map(chemical => (
                <div className="stack-item" key={chemical.id}>
                  <div className="stack-item-main">
                    <strong>{chemical.name}</strong>
                    <span>
                      {chemical.family}
                      {' · '}
                      {chemical.stage === 'AUTRE' ? 'Produit personnalisé' : CHEMICAL_STAGE_LABELS[chemical.stage]}
                    </span>
                  </div>
                  <div className="inline-actions">
                    <div className="stack-item-side">
                      <strong>{decimal(chemical.stock)} {chemical.unit}</strong>
                      <span>seuil {decimal(chemical.minStock)} {chemical.unit}</span>
                    </div>
                    <Badge tone={chemical.lowStock ? 'warning' : 'success'}>
                      {chemical.lowStock ? 'Stock faible' : 'Disponible'}
                    </Badge>
                    {canManage && (
                      <button
                        type="button" className="btn btn-secondary btn-sm"
                        onClick={() => setReplenished(chemical)}
                      >
                        <Icon name="plus" size={13} /> Stock
                      </button>
                    )}
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </Card>

      {catalogOpen && (
        <CatalogDrawer
          onClose={() => setCatalogOpen(false)}
          onAdded={async name => {
            await reload()
            notify(`${name} ajouté au stock chimique.`)
            setCatalogOpen(false)
          }}
        />
      )}

      {replenished && (
        <ReplenishDrawer
          chemical={replenished}
          onClose={() => setReplenished(null)}
          onAdded={async () => {
            await reload()
            notify('Entrée de stock enregistrée.')
            setReplenished(null)
          }}
        />
      )}
    </>
  )
}

function CatalogDrawer({ onClose, onAdded }: { onClose: () => void; onAdded: (name: string) => Promise<void> }) {
  const catalog = useResource<CatalogEntry[]>(() => erpApi.chemicalCatalog())
  const [name, setName] = useState('')

  const { busy, formError, errorFor, submit } = useSubmit(async () => {
    await erpApi.createChemical(name)
    await onAdded(name)
  }, 'Échec de l’ajout.')

  const available = (catalog.data ?? []).filter(entry => !entry.inStock)

  return (
    <Drawer
      eyebrow="Catalogue chimique" title="Nouveau produit"
      subtitle="Seuls les produits du catalogue de la tannerie peuvent être ajoutés."
      onClose={onClose}
    >
      {catalog.loading ? <LoadingBlock /> : (
        <Form bleed onSubmit={submit}>
          <FormSection title="Produit" description="Chaque produit démarre à 150 kg, avec un seuil d’alerte à 20 kg.">
            <Field label="Produit du catalogue" required error={errorFor('name')}>
              <Select required autoFocus value={name} onChange={event => setName(event.target.value)}>
                <option value="">Choisir…</option>
                {available.map(entry => (
                  <option key={entry.id} value={entry.name}>{entry.name} — {entry.family}</option>
                ))}
              </Select>
            </Field>
            <dl className="readonly-grid">
              <dt>Stock initial</dt><dd>150 kg</dd>
              <dt>Seuil minimum</dt><dd>20 kg</dd>
            </dl>
          </FormSection>

          {formError && <FormAlert message={formError} />}

          <FormFooter>
            <button type="button" className="btn btn-secondary" onClick={onClose}>Annuler</button>
            <button className="btn btn-primary" disabled={busy || !name}>
              {busy ? 'Ajout…' : 'Ajouter au stock'}
            </button>
          </FormFooter>
        </Form>
      )}
    </Drawer>
  )
}

function ReplenishDrawer({ chemical, onClose, onAdded }: {
  chemical: Chemical; onClose: () => void; onAdded: () => Promise<void>
}) {
  const [quantity, setQuantity] = useState('')
  const [reason, setReason] = useState('Réception fournisseur')

  const { busy, formError, errorFor, submit } = useSubmit(async () => {
    await erpApi.addChemicalStock(chemical.id, Number(quantity), reason)
    await onAdded()
  }, 'Échec de l’entrée de stock.')

  return (
    <Drawer
      eyebrow="Réapprovisionnement" title={chemical.name}
      subtitle={`Stock actuel : ${decimal(chemical.stock)} ${chemical.unit}`}
      onClose={onClose}
    >
      <Form bleed onSubmit={submit}>
        <FormSection title="Entrée de stock" description="Le mouvement est tracé dans l’historique du produit.">
          <Field label={`Quantité (${chemical.unit})`} required error={errorFor('quantity')}>
            <input
              required autoFocus type="number" min="0.001" step="any" placeholder="0,000" value={quantity}
              onChange={event => setQuantity(event.target.value)}
            />
          </Field>
          <Field label="Motif" required error={errorFor('reason')}>
            <input required value={reason} onChange={event => setReason(event.target.value)} />
          </Field>
        </FormSection>

        {formError && <FormAlert message={formError} />}

        <FormFooter note={Number(quantity) > 0 ? `Nouveau stock : ${decimal(chemical.stock + Number(quantity))} ${chemical.unit}` : undefined}>
          <button type="button" className="btn btn-secondary" onClick={onClose}>Annuler</button>
          <button className="btn btn-primary" disabled={busy}>{busy ? 'Ajout…' : 'Ajouter le stock'}</button>
        </FormFooter>
      </Form>
    </Drawer>
  )
}

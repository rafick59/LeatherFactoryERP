import { useState } from 'react'
import { Badge, Card, CardHeader, EmptyState, ErrorBanner, LoadingBlock, Modal } from '../../components/ui'
import { useWorkspace } from '../../app/WorkspaceContext'
import { erpApi } from '../../lib/api'
import { decimal, formatDate, formatDateTime } from '../../lib/format'
import { useResource } from '../../lib/useResource'
import type { HideKind, Lot, LotComposition, LotHistory, LotStatus } from '../../types/domain'
import {
  HIDE_KIND_LABELS, LOT_STATUS_LABELS, PRODUCT_TYPE_LABELS, PURCHASE_QUALITY_LABELS, STAGE_LABELS,
} from '../../types/domain'

const STATUS_TONE: Record<LotStatus, 'neutral' | 'info' | 'brand' | 'success' | 'accent'> = {
  RECU: 'neutral', RIVIERE: 'info', ROUTANAGE: 'brand', FINI: 'success', VENDU: 'accent',
}

export function LotsPage() {
  const { lots, loading } = useWorkspace()
  const [selected, setSelected] = useState<Lot | null>(null)

  return (
    <Card>
      <CardHeader
        eyebrow="Traçabilité" title="Lots de production"
        description="Sélectionnez un lot pour consulter son parcours complet."
        actions={<Badge>{lots.length} lot(s)</Badge>}
      />
      {loading ? <LoadingBlock rows={5} /> : lots.length === 0 ? (
        <EmptyState description="Les lots apparaissent dès la première mise en lot." />
      ) : (
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Lot</th><th>Fournisseur</th><th>Type</th><th>Réception</th>
                <th className="numeric">Poids</th><th className="numeric">Pièces</th><th>Statut</th>
              </tr>
            </thead>
            <tbody>
              {lots.map(lot => (
                <tr
                  key={lot.id}
                  className={selected?.id === lot.id ? 'row-interactive row-selected' : 'row-interactive'}
                  onClick={() => setSelected(lot)}
                >
                  <td><strong>{lot.id}</strong></td>
                  <td>{lot.supplierName}</td>
                  <td>{HIDE_KIND_LABELS[lot.hideKind as HideKind]}</td>
                  <td>{formatDate(lot.receptionDate)}</td>
                  <td className="numeric">{decimal(lot.receivedWeightKg)} kg</td>
                  <td className="numeric">{lot.receivedPieces}</td>
                  <td><Badge tone={STATUS_TONE[lot.status]}>{LOT_STATUS_LABELS[lot.status]}</Badge></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {selected && <LotDetail lot={selected} onClose={() => setSelected(null)} />}
    </Card>
  )
}

/**
 * Détail d'un lot. L'identité, le stock et l'impression du dossier restent affichés même
 * si l'historique ne se charge pas : le panneau n'est jamais vide.
 */
function LotDetail({ lot, onClose }: { lot: Lot; onClose: () => void }) {
  const history = useResource<LotHistory>(() => erpApi.lotHistory(lot.id), [lot.id])
  const composition = useResource<LotComposition>(() => erpApi.lotComposition(lot.id), [lot.id])

  return (
    <Modal
      eyebrow="Traçabilité du lot" title={lot.id}
      subtitle="Traitements, paramètres de foulon et consommations chimiques."
      onClose={onClose}
    >
      <div className="inline-actions" style={{ justifyContent: 'space-between' }}>
        <Badge tone={STATUS_TONE[lot.status]}>{LOT_STATUS_LABELS[lot.status]}</Badge>
        <a className="btn btn-secondary btn-sm" href={erpApi.lotDossierUrl(lot.id)} target="_blank" rel="noreferrer">
          Imprimer le dossier du lot
        </a>
      </div>

      <dl className="readonly-grid">
        <dt>Espèce</dt><dd>{HIDE_KIND_LABELS[lot.hideKind]}</dd>
        <dt>Qualité d’achat</dt>
        <dd>{lot.purchaseQuality ? PURCHASE_QUALITY_LABELS[lot.purchaseQuality] : '—'}</dd>
        <dt>Mise en lot</dt><dd>{formatDate(lot.receptionDate)}</dd>
        <dt>Reçu</dt><dd>{lot.receivedPieces} peaux · {decimal(lot.receivedWeightKg)} kg</dd>
        <dt>{(composition.data?.suppliers.length ?? 0) > 1 ? 'Fournisseurs' : 'Fournisseur'}</dt>
        <dd>{composition.data?.suppliers.join(', ') ?? lot.supplierName}</dd>
        {lot.drumNumber && <><dt>Foulon</dt><dd>{lot.drumNumber}</dd></>}
      </dl>

      {composition.data && composition.data.origins.length > 0 && (
        <section>
          <h3 style={{ marginBottom: 8 }}>Réceptions d’origine</h3>
          <ul className="lot-summary-origins">
            {composition.data.origins.map(origin => (
              <li key={`${origin.purchaseId}-${origin.quality}-${origin.pieces}`}>
                {origin.purchaseId} · {origin.supplier} · qualité {PURCHASE_QUALITY_LABELS[origin.quality]}
                {' · '}{origin.pieces} peaux
                {origin.kilograms > 0 ? ` · ${decimal(origin.kilograms)} kg` : ''}
              </li>
            ))}
          </ul>
        </section>
      )}

      {lot.balances.length > 0 && (
        <section>
          <h3 style={{ marginBottom: 8 }}>Stock du lot</h3>
          <div className="inline-actions">
            {lot.balances.map((balance, index) => (
              <Badge key={`${balance.stage}-${balance.quality}-${index}`} tone="brand">
                {STAGE_LABELS[balance.stage]} · {PRODUCT_TYPE_LABELS[balance.productType]} · {balance.quality}
                {' · '}{balance.pieces} peaux · {decimal(balance.squareFeet)} pi²
              </Badge>
            ))}
          </div>
        </section>
      )}

      {history.error && <ErrorBanner message={history.error} />}
      {history.loading && <LoadingBlock rows={4} />}

      {history.data && (
        <div className="grid-aside">
          <div>
            <h3 style={{ marginBottom: 10 }}>Traitements</h3>
            {history.data.treatments.length === 0 ? <EmptyState description="Aucun traitement enregistré." /> : (
              <div className="stack-list">
                {history.data.treatments.map((treatment, index) => (
                  <div className="stack-item" key={`${treatment.stage}-${index}`} style={{ display: 'grid', gap: 6 }}>
                    <div className="inline-actions" style={{ justifyContent: 'space-between' }}>
                      <strong>{STAGE_LABELS[treatment.stage]}</strong>
                      <Badge tone={treatment.status === 'TERMINE' ? 'success' : 'info'}>
                        {treatment.status === 'TERMINE' ? 'Terminé' : 'En cours'}
                      </Badge>
                    </div>
                    <p className="muted" style={{ fontSize: 12 }}>
                      {formatDateTime(treatment.startedAt)} → {treatment.completedAt
                        ? formatDateTime(treatment.completedAt)
                        : `fin prévue ${formatDateTime(treatment.expectedEndAt)}`}
                      {' · '}{treatment.operatorName}
                      {' · '}{treatment.drumNumber ? `foulon ${treatment.drumNumber}` : `outil ${treatment.toolName ?? '—'}`}
                    </p>
                    <p className="muted" style={{ fontSize: 12 }}>
                      Entrée {treatment.inputPieces} · sortie {treatment.outputPieces ?? '—'}
                      {' · pertes '}{treatment.wastePieces ?? '—'}
                      {' · '}{decimal(treatment.inputKilograms)} kg · eau {decimal(treatment.waterVolumeLitres)} L
                    </p>
                    <p className="muted" style={{ fontSize: 12 }}>
                      Température {treatment.temperatureStartC ?? '—'} → {treatment.temperatureEndC ?? '—'} °C
                      {' · '}pH {treatment.phStart ?? '—'} → {treatment.phEnd ?? '—'}
                    </p>
                    {treatment.chemicalUsages.length > 0 && (
                      <div className="inline-actions">
                        {treatment.chemicalUsages.map(usage => (
                          <Badge key={`${usage.chemicalId}-${usage.quantity}`}>
                            {usage.chemicalName} · {decimal(usage.quantity)} {usage.unit}
                          </Badge>
                        ))}
                      </div>
                    )}
                  </div>
                ))}
              </div>
            )}
          </div>

          <div>
            <h3 style={{ marginBottom: 10 }}>Journal du lot</h3>
            {history.data.events.length === 0 ? <EmptyState description="Aucun événement." /> : (
              <div className="timeline">
                {history.data.events.map((event, index) => (
                  <div className="timeline-item" key={`${event.occurredAt}-${index}`}>
                    <i className="timeline-dot" />
                    <div>
                      <strong>{event.title}</strong>
                      <p>{event.description}</p>
                    </div>
                    <time>{formatDateTime(event.occurredAt)}</time>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      )}
    </Modal>
  )
}

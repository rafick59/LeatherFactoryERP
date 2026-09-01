import { useState } from 'react'
import { Badge, Card, CardHeader, EmptyState, LoadingBlock, Modal } from '../../components/ui'
import { useWorkspace } from '../../app/WorkspaceContext'
import { erpApi } from '../../lib/api'
import { decimal, formatDate, formatDateTime } from '../../lib/format'
import type { HideKind, LotHistory, LotStatus } from '../../types/domain'
import { HIDE_KIND_LABELS, LOT_STATUS_LABELS, STAGE_LABELS } from '../../types/domain'

const STATUS_TONE: Record<LotStatus, 'neutral' | 'info' | 'brand' | 'success' | 'accent'> = {
  RECU: 'neutral', RIVIERE: 'info', ROUTANAGE: 'brand', FINI: 'success', VENDU: 'accent',
}

export function LotsPage() {
  const { lots, loading } = useWorkspace()
  const [selectedId, setSelectedId] = useState<string | null>(null)
  const [history, setHistory] = useState<LotHistory | null>(null)
  const [historyLoading, setHistoryLoading] = useState(false)

  const openLot = async (lotId: string) => {
    setSelectedId(lotId)
    setHistory(null)
    setHistoryLoading(true)
    try {
      setHistory(await erpApi.lotHistory(lotId))
    } finally {
      setHistoryLoading(false)
    }
  }

  return (
    <Card>
      <CardHeader
        eyebrow="Traçabilité" title="Lots de production"
        description="Sélectionnez un lot pour consulter son parcours complet."
        actions={<Badge>{lots.length} lot(s)</Badge>}
      />
      {loading ? <LoadingBlock rows={5} /> : lots.length === 0 ? (
        <EmptyState description="Les lots apparaissent dès le premier achat enregistré." />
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
                  className={selectedId === lot.id ? 'row-interactive row-selected' : 'row-interactive'}
                  onClick={() => void openLot(lot.id)}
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

      {selectedId && (
        <Modal
          eyebrow="Traçabilité du lot" title={selectedId}
          subtitle="Traitements, paramètres de foulon et consommations chimiques."
          onClose={() => setSelectedId(null)}
        >
          {historyLoading && <LoadingBlock rows={4} />}
          {!historyLoading && history && (
            <div className="grid-aside">
              <div>
                <h3 style={{ marginBottom: 10 }}>Traitements</h3>
                {history.treatments.length === 0 ? <EmptyState description="Aucun traitement enregistré." /> : (
                  <div className="stack-list">
                    {history.treatments.map((treatment, index) => (
                      <div className="stack-item" key={`${treatment.stage}-${index}`} style={{ display: 'grid', gap: 6 }}>
                        <div className="inline-actions" style={{ justifyContent: 'space-between' }}>
                          <strong>{STAGE_LABELS[treatment.stage]}</strong>
                          <Badge tone="brand">{treatment.treatmentMinutes} min</Badge>
                        </div>
                        <p className="muted" style={{ fontSize: 12 }}>
                          {formatDateTime(treatment.startedAt)} → {formatDateTime(treatment.completedAt)}
                          {' · '}{treatment.operatorName} · foulon {treatment.drumNumber}
                        </p>
                        <p className="muted" style={{ fontSize: 12 }}>
                          Entrée {treatment.inputPieces} · sortie {treatment.outputPieces} · pertes {treatment.wastePieces}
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
                {history.events.length === 0 ? <EmptyState description="Aucun événement." /> : (
                  <div className="timeline">
                    {history.events.map((event, index) => (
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
      )}
    </Card>
  )
}

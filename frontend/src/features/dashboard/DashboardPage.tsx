import { Card, CardHeader, EmptyState, ErrorBanner, Kpi, LoadingBlock } from '../../components/ui'
import { erpApi } from '../../lib/api'
import { decimal, formatDateTime, money } from '../../lib/format'
import { useResource } from '../../lib/useResource'
import type { Dashboard } from '../../types/domain'

const FLOW = [
  ['Réception', 'Achat fournisseur et contrôle du lot de peaux brutes'],
  ['Rivière', 'Travail en foulon ; sortie en Wet Blue classé ABC, D ou E'],
  ['Routanage', 'Retannage et travail humide du Wet Blue'],
  ['Finition', 'Cuir fini, prêt pour la vente'],
]

export function DashboardPage() {
  const { data, error, loading } = useResource<Dashboard>(() => erpApi.dashboard())

  if (error) return <ErrorBanner message={error} />
  if (loading || !data) return <Card><LoadingBlock rows={4} /></Card>

  return (
    <>
      <section className="grid-4">
        <Kpi label="Lots actifs" value={data.activeLots} hint="En cours de traitement" icon="lots" tone="brand" />
        <Kpi label="En rivière" value={data.lotsInRiviere} hint="Foulon en cours" icon="production" tone="info" />
        <Kpi label="Produits finis" value={data.finishedLots} hint="Lots arrivés en finition" icon="scale" tone="success" />
        <Kpi label="Alertes chimie" value={data.chemicalAlerts} hint="Produits sous le seuil" icon="flask" tone="warning" />
      </section>

      <section className="grid-4">
        <Kpi label="Wet Blue en stock" value={decimal(data.wetBlueStockPieces)} hint="peaux disponibles" icon="stocks" tone="info" />
        <Kpi label="Cuir fini en stock" value={`${decimal(data.finishedStockSquareFeet)} pi²`} hint="surface disponible" icon="stocks" tone="success" />
        <Kpi label="En routanage" value={data.lotsInRoutanage} hint="Lots en retannage" icon="production" tone="violet" />
        <Kpi label="Traitements" value={data.completedTreatments} hint="Opérations enregistrées" icon="check" tone="brand" />
      </section>

      {data.finance && (
        <section className="grid-4">
          <Kpi
            label="CA du mois" value={money(data.finance.monthRevenue)}
            hint={`${data.finance.monthSalesCount} vente(s)`} icon="sales" tone="success"
          />
          <Kpi label="Achats du mois" value={money(data.finance.monthPurchases)} hint="Peaux brutes" icon="purchases" tone="warning" />
          <Kpi label="Charges du mois" value={money(data.finance.monthExpenses)} hint="Charges d’exploitation" icon="wallet" tone="violet" />
          <Kpi
            label="Résultat du mois" value={money(data.finance.monthResult)}
            hint={`CA annuel : ${money(data.finance.yearRevenue)}`} icon="accounting"
            tone={data.finance.monthResult < 0 ? 'danger' : 'brand'} negative={data.finance.monthResult < 0}
          />
        </section>
      )}

      <section className="grid-aside">
        <Card>
          <CardHeader eyebrow="Flux métier" title="Cycle de la tannerie" />
          <div className="card-body">
            <div className="flow">
              {FLOW.map(([name, description], index) => (
                <div className="flow-step" key={name}>
                  <span className="flow-index">{index + 1}</span>
                  <div>
                    <strong>{name}</strong>
                    <p>{description}</p>
                  </div>
                </div>
              ))}
            </div>
          </div>
        </Card>

        <Card>
          <CardHeader eyebrow="Journal" title="Événements récents" />
          <div className="card-body">
            {data.recentEvents.length === 0 ? (
              <EmptyState description="Les réceptions, traitements et ventes apparaîtront ici." />
            ) : (
              <div className="timeline">
                {data.recentEvents.map(event => (
                  <div className="timeline-item" key={event.id}>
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
        </Card>
      </section>
    </>
  )
}

import { useMemo, useState } from 'react'
import { Badge, Card, CardHeader, EmptyState, ErrorBanner, Kpi, LoadingBlock } from '../../components/ui'
import { Field, Form, FormAlert, FormFooter, FormGrid, FormSection, Select } from '../../components/form'
import { Icon } from '../../components/Icon'
import { useSession } from '../../app/SessionContext'
import { useToast } from '../../app/ToastContext'
import { erpApi } from '../../lib/api'
import { formatDate, formatMonth, money, toDateInput } from '../../lib/format'
import { useResource } from '../../lib/useResource'
import { useSubmit } from '../../lib/useSubmit'
import { EXPENSE_CATEGORIES, EXPENSE_CATEGORY_LABELS } from '../../types/domain'
import type { AccountingSummary, Expense, ExpenseCategory, LedgerEntry } from '../../types/domain'

const startOfYear = () => toDateInput(new Date(new Date().getFullYear(), 0, 1))

export function AccountingPage() {
  const { can } = useSession()
  const { notify } = useToast()
  const [from, setFrom] = useState(startOfYear)
  const [to, setTo] = useState(() => toDateInput(new Date()))

  const summary = useResource<AccountingSummary>(() => erpApi.accountingSummary(from, to), [from, to])
  const ledger = useResource<LedgerEntry[]>(() => erpApi.ledger(from, to), [from, to])
  const expenses = useResource<Expense[]>(() => erpApi.expenses(from, to), [from, to])

  const refreshAll = async () => {
    await Promise.all([summary.reload(), ledger.reload(), expenses.reload()])
  }

  return (
    <>
      <Card>
        <CardHeader
          eyebrow="Période" title="Exercice analysé"
          description="Le journal et le compte de résultat sont recalculés sur la période choisie."
        />
        <div className="card-body">
          <FormGrid cols={3}>
            <Field label="Du">
              <input type="date" value={from} max={to} onChange={event => setFrom(event.target.value)} />
            </Field>
            <Field label="Au">
              <input type="date" value={to} min={from} onChange={event => setTo(event.target.value)} />
            </Field>
            <Field label="Raccourcis">
              <Select
                value=""
                onChange={event => {
                  const now = new Date()
                  if (event.target.value === 'month') setFrom(toDateInput(new Date(now.getFullYear(), now.getMonth(), 1)))
                  if (event.target.value === 'quarter') setFrom(toDateInput(new Date(now.getFullYear(), now.getMonth() - 2, 1)))
                  if (event.target.value === 'year') setFrom(startOfYear())
                  setTo(toDateInput(now))
                }}
              >
                <option value="">Choisir une période…</option>
                <option value="month">Mois en cours</option>
                <option value="quarter">3 derniers mois</option>
                <option value="year">Année en cours</option>
              </Select>
            </Field>
          </FormGrid>
        </div>
      </Card>

      {summary.error && <ErrorBanner message={summary.error} />}
      {summary.loading && <Card><LoadingBlock rows={3} /></Card>}

      {summary.data && (
        <>
          <section className="grid-4">
            <Kpi
              label="Chiffre d’affaires" value={money(summary.data.revenue)}
              hint={`${summary.data.salesCount} vente(s)`} icon="sales" tone="success"
            />
            <Kpi
              label="Achats de peaux" value={money(summary.data.purchases)}
              hint={`${summary.data.purchaseCount} réception(s)`} icon="purchases" tone="warning"
            />
            <Kpi
              label="Charges" value={money(summary.data.expenses)}
              hint={`${summary.data.expenseCount} écriture(s)`} icon="wallet" tone="violet"
            />
            <Kpi
              label="Résultat" value={money(summary.data.netResult)}
              hint={`Marge brute : ${money(summary.data.grossMargin)}`} icon="accounting"
              tone={summary.data.netResult < 0 ? 'danger' : 'brand'} negative={summary.data.netResult < 0}
            />
          </section>

          <section className="grid-aside">
            <Card>
              <CardHeader eyebrow="Évolution" title="Produits et coûts par mois" />
              <div className="card-body">
                <MonthlyChart points={summary.data.monthly} />
                <div className="legend" style={{ marginTop: 14 }}>
                  <span className="legend-item">
                    <i className="legend-swatch" style={{ background: 'var(--brand)' }} /> Chiffre d’affaires
                  </span>
                  <span className="legend-item">
                    <i className="legend-swatch" style={{ background: 'var(--accent)' }} /> Achats + charges
                  </span>
                </div>
              </div>
            </Card>

            <Card>
              <CardHeader eyebrow="Répartition" title="Charges par catégorie" />
              <div className="card-body">
                {summary.data.expensesByCategory.length === 0 ? (
                  <EmptyState description="Aucune charge saisie sur la période." />
                ) : (
                  <div className="stack-list">
                    {summary.data.expensesByCategory.map(category => (
                      <div className="stack-item" key={category.category}>
                        <div className="stack-item-main"><strong>{category.label}</strong></div>
                        <div className="stack-item-side"><strong>{money(category.amount)}</strong></div>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            </Card>
          </section>

          <section className="grid-2">
            <PartnerCard title="Principaux clients" partners={summary.data.topClients} />
            <PartnerCard title="Principaux fournisseurs" partners={summary.data.topSuppliers} />
          </section>
        </>
      )}

      {can('ACCOUNTING_MANAGE') && (
        <ExpenseSection
          expenses={expenses.data ?? []}
          loading={expenses.loading}
          onChanged={async (message: string) => {
            await refreshAll()
            notify(message)
          }}
        />
      )}

      <Card>
        <CardHeader
          eyebrow="Journal" title="Écritures de la période"
          actions={<Badge>{ledger.data?.length ?? 0} écriture(s)</Badge>}
        />
        {ledger.loading ? <LoadingBlock rows={4} /> : !ledger.data?.length ? (
          <EmptyState description="Aucune opération sur la période." />
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Date</th><th>Type</th><th>Référence</th><th>Libellé</th><th>Tiers</th>
                  <th className="numeric">Débit</th><th className="numeric">Crédit</th>
                </tr>
              </thead>
              <tbody>
                {ledger.data.map(entry => (
                  <tr key={`${entry.type}-${entry.reference}`}>
                    <td>{formatDate(entry.date)}</td>
                    <td>
                      <Badge tone={entry.type === 'VENTE' ? 'success' : entry.type === 'ACHAT' ? 'warning' : 'violet'}>
                        {entry.typeLabel}
                      </Badge>
                    </td>
                    <td><strong>{entry.reference}</strong></td>
                    <td>{entry.label}</td>
                    <td>{entry.counterparty}</td>
                    <td className="numeric">{entry.debit > 0 ? money(entry.debit) : '—'}</td>
                    <td className="numeric">{entry.credit > 0 ? money(entry.credit) : '—'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </Card>
    </>
  )
}

function PartnerCard({ title, partners }: { title: string; partners: AccountingSummary['topClients'] }) {
  return (
    <Card>
      <CardHeader title={title} />
      <div className="card-body">
        {partners.length === 0 ? <EmptyState description="Aucune opération." /> : (
          <div className="stack-list">
            {partners.map(partner => (
              <div className="stack-item" key={partner.name}>
                <div className="stack-item-main">
                  <strong>{partner.name}</strong>
                  <small>{partner.operations} opération(s)</small>
                </div>
                <div className="stack-item-side"><strong>{money(partner.amount)}</strong></div>
              </div>
            ))}
          </div>
        )}
      </div>
    </Card>
  )
}

function MonthlyChart({ points }: { points: AccountingSummary['monthly'] }) {
  const scale = useMemo(() => {
    const peak = points.reduce(
      (max, point) => Math.max(max, point.revenue, point.purchases + point.expenses), 0)
    return peak > 0 ? peak : 1
  }, [points])

  if (points.length === 0) return <EmptyState description="Aucune donnée sur la période." />

  return (
    <div className="bar-chart">
      {points.map(point => {
        const costs = point.purchases + point.expenses
        return (
          <div className="bar-column" key={point.month}>
            <div className="bar-pair">
              <i
                className="bar bar-revenue" title={`Chiffre d’affaires : ${money(point.revenue)}`}
                style={{ height: `${Math.max(3, (point.revenue / scale) * 130)}px` }}
              />
              <i
                className="bar bar-cost" title={`Achats + charges : ${money(costs)}`}
                style={{ height: `${Math.max(3, (costs / scale) * 130)}px` }}
              />
            </div>
            <span>{formatMonth(point.month)}</span>
          </div>
        )
      })}
    </div>
  )
}

function ExpenseSection({ expenses, loading, onChanged }: {
  expenses: Expense[]; loading: boolean; onChanged: (message: string) => Promise<void>
}) {
  const [label, setLabel] = useState('')
  const [category, setCategory] = useState<ExpenseCategory>(EXPENSE_CATEGORIES[0])
  const [amount, setAmount] = useState('')
  const [expenseDate, setExpenseDate] = useState(() => toDateInput(new Date()))
  const [notes, setNotes] = useState('')
  const [removalError, setRemovalError] = useState('')

  const { busy, formError, errorFor, submit } = useSubmit(async () => {
    await erpApi.createExpense({ label: label.trim(), category, amount: Number(amount), expenseDate, notes: notes.trim() })
    setLabel('')
    setAmount('')
    setNotes('')
    await onChanged('Charge enregistrée.')
  }, 'Échec de l’enregistrement.')

  const remove = async (expense: Expense) => {
    setRemovalError('')
    try {
      await erpApi.deleteExpense(expense.id)
      await onChanged('Charge supprimée.')
    } catch (cause) {
      setRemovalError(cause instanceof Error ? cause.message : 'Échec de la suppression.')
    }
  }

  return (
    <section className="grid-aside">
      <Card>
        <CardHeader eyebrow="Saisie" title="Nouvelle charge" />
        <Form onSubmit={submit}>
          <FormSection title="Charge" description="Salaires, énergie, maintenance et autres charges d’exploitation.">
            <Field label="Libellé" required error={errorFor('label')}>
              <input required value={label} onChange={event => setLabel(event.target.value)} />
            </Field>
            <FormGrid>
              <Field label="Catégorie" required error={errorFor('category')}>
                <Select value={category} onChange={event => setCategory(event.target.value as ExpenseCategory)}>
                  {EXPENSE_CATEGORIES.map(item => (
                    <option key={item} value={item}>{EXPENSE_CATEGORY_LABELS[item]}</option>
                  ))}
                </Select>
              </Field>
              <Field label="Montant (DT)" required error={errorFor('amount')}>
                <input
                  required type="number" min="0.001" step="any" placeholder="0,000" value={amount}
                  onChange={event => setAmount(event.target.value)}
                />
              </Field>
            </FormGrid>
            <Field label="Date" required error={errorFor('expenseDate')}>
              <input
                required type="date" max={toDateInput(new Date())} value={expenseDate}
                onChange={event => setExpenseDate(event.target.value)}
              />
            </Field>
            <Field label="Notes" hint="Facultatif : référence de facture, précision de contexte.">
              <textarea rows={2} value={notes} onChange={event => setNotes(event.target.value)} />
            </Field>
          </FormSection>

          {formError && <FormAlert message={formError} />}

          <FormFooter>
            <button className="btn btn-primary" disabled={busy}>{busy ? 'Enregistrement…' : 'Enregistrer la charge'}</button>
          </FormFooter>
        </Form>
      </Card>

      <Card>
        <CardHeader eyebrow="Historique" title="Charges de la période" />
        <div className="card-body">
          {removalError && <FormAlert message={removalError} />}
          {loading ? <LoadingBlock /> : expenses.length === 0 ? (
            <EmptyState description="Aucune charge sur la période sélectionnée." />
          ) : (
            <div className="stack-list">
              {expenses.map(expense => (
                <div className="stack-item" key={expense.id}>
                  <div className="stack-item-main">
                    <strong>{expense.label}</strong>
                    <span>{expense.categoryLabel} · {formatDate(expense.expenseDate)}</span>
                    <small>Saisie par {expense.createdBy}</small>
                  </div>
                  <div className="inline-actions">
                    <div className="stack-item-side"><strong>{money(expense.amount)}</strong></div>
                    <button
                      type="button" className="btn btn-danger btn-icon" aria-label="Supprimer la charge"
                      onClick={() => void remove(expense)}
                    >
                      <Icon name="trash" size={15} />
                    </button>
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

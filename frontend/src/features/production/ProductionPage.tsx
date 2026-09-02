import { useEffect, useMemo, useState } from 'react'
import { Badge, Card, CardHeader, EmptyState, LoadingBlock } from '../../components/ui'
import {
  Field, Form, FormAlert, FormFooter, FormGrid, FormSection, ReadOnlyValue, Select,
} from '../../components/form'
import { DurationInput, humanDuration } from '../../components/DurationInput'
import { Icon } from '../../components/Icon'
import { useToast } from '../../app/ToastContext'
import { useWorkspace } from '../../app/WorkspaceContext'
import { erpApi } from '../../lib/api'
import { decimal, formatDateTime, toDateTimeLocal } from '../../lib/format'
import { useResource } from '../../lib/useResource'
import { useSubmit } from '../../lib/useSubmit'
import { HIDE_KIND_LABELS, PURCHASE_QUALITY_LABELS, QUALITY_GRADES, STAGE_LABELS } from '../../types/domain'
import type { Lot, ProductStage, QualityGrade, TreatmentSheet, TreatmentStage } from '../../types/domain'

/** Une étape n'est saisissable que dans l'ordre Rivière → Routanage → Finition. */
const NEXT_STAGE: Record<string, TreatmentStage> = {
  RECU: 'RIVIERE', RIVIERE: 'ROUTANAGE', ROUTANAGE: 'FINITION',
  // Un lot fini peut recevoir une finition supplémentaire.
  FINI: 'FINITION',
}

/** Étape dont provient la matière consommée par le traitement. */
const SOURCE_STAGE: Record<TreatmentStage, ProductStage | null> = {
  RIVIERE: null, // les peaux brutes reçues, pas encore de solde qualité
  ROUTANAGE: 'RIVIERE',
  FINITION: 'ROUTANAGE',
}

/** La Finition travaille à l'outil ; les deux autres étapes au foulon. */
const usesDrum = (stage: TreatmentStage) => stage !== 'FINITION'

/**
 * Soldes consommés par l'étape. Une finition supplémentaire repart du cuir déjà fini,
 * faute de stock restant à l'étape précédente.
 */
const sourceBalances = (lot: Lot, stage: TreatmentStage) => {
  const source = SOURCE_STAGE[stage]
  if (source === null) return []
  const previous = lot.balances.filter(balance => balance.stage === source)
  return previous.length > 0 ? previous : lot.balances.filter(balance => balance.stage === stage)
}

const availableAtStage = (lot: Lot, stage: TreatmentStage) =>
  SOURCE_STAGE[stage] === null
    ? lot.receivedPieces
    : sourceBalances(lot, stage).reduce((total, balance) => total + balance.pieces, 0)

export function ProductionPage({ focusSheetId, onFocusHandled }: {
  focusSheetId?: string | null
  onFocusHandled?: () => void
} = {}) {
  // Les fiches en cours suivent le rafraîchissement global : « Actualiser » recharge
  // les lots, et la liste des lots lançables en dépend.
  const { lots } = useWorkspace()
  const pending = useResource<TreatmentSheet[]>(() => erpApi.pendingSheets(), [lots])
  const [openSheet, setOpenSheet] = useState<TreatmentSheet | null>(null)

  // Une notification ouvre directement la fiche qu'elle désigne.
  useEffect(() => {
    if (!focusSheetId) return
    const sheet = pending.data?.find(item => item.id === focusSheetId)
    if (sheet) {
      setOpenSheet(sheet)
      onFocusHandled?.()
    }
  }, [focusSheetId, pending.data, onFocusHandled])

  return (
    <>
      <PendingSheets
        sheets={pending.data ?? []}
        loading={pending.loading}
        selectedId={openSheet?.id ?? null}
        onOpen={setOpenSheet}
      />
      {openSheet
        ? <ResultsForm sheet={openSheet} onClose={() => setOpenSheet(null)} onRecorded={() => { setOpenSheet(null); void pending.reload() }} />
        : <StartForm
            busyLots={new Set((pending.data ?? []).map(sheet => sheet.lotId))}
            onOpenSheet={setOpenSheet}
            pendingSheets={pending.data ?? []}
            onStarted={() => void pending.reload()}
          />}
    </>
  )
}

function PendingSheets({ sheets, loading, selectedId, onOpen }: {
  sheets: TreatmentSheet[]; loading: boolean; selectedId: string | null; onOpen: (sheet: TreatmentSheet) => void
}) {
  const now = Date.now()
  return (
    <Card>
      <CardHeader
        eyebrow="Foulons" title="Traitements en cours"
        description="Une fiche reste ouverte jusqu’à la saisie de ses résultats."
        actions={<Badge>{sheets.length} fiche(s)</Badge>}
      />
      <div className="card-body">
        {loading ? <LoadingBlock rows={2} /> : sheets.length === 0 ? (
          <EmptyState title="Aucun traitement en cours" description="Lancez un traitement pour ouvrir une fiche." />
        ) : (
          <div className="stack-list">
            {sheets.map(sheet => {
              const finished = new Date(sheet.expectedEndAt).getTime() <= now
              return (
                <button
                  key={sheet.id} type="button"
                  className={selectedId === sheet.id ? 'sheet-row selected' : 'sheet-row'}
                  onClick={() => onOpen(sheet)}
                >
                  <span className="stack-item-main">
                    <strong>{sheet.lotId} · {sheet.stageLabel}</strong>
                    <span>
                      {sheet.drumNumber ? `Foulon ${sheet.drumNumber}` : `Outil ${sheet.toolName ?? '—'}`}
                      {' · '}{sheet.operatorName} · {sheet.inputPieces} peaux
                    </span>
                    <small>Fin prévue {formatDateTime(sheet.expectedEndAt)}</small>
                  </span>
                  <span className="inline-actions">
                    <Badge tone={finished ? 'warning' : 'info'}>
                      {finished ? 'Résultats attendus' : 'En cours'}
                    </Badge>
                    <Icon name="chevron" size={16} />
                  </span>
                </button>
              )
            })}
          </div>
        )}
      </div>
    </Card>
  )
}

/** Ce que l'atelier doit savoir du lot qu'il s'apprête à traiter : volume et provenance. */
function LotSummary({ lot }: { lot: Lot }) {
  const composition = useResource(() => erpApi.lotComposition(lot.id), [lot.id])
  const suppliers = composition.data?.suppliers ?? (lot.supplierName ? [lot.supplierName] : [])

  return (
    <div className="lot-summary">
      <div className="lot-summary-figures">
        <span><small>Peaux du lot</small><strong>{lot.receivedPieces}</strong></span>
        <span><small>Poids total</small><strong>{decimal(lot.receivedWeightKg)} kg</strong></span>
        <span>
          <small>Qualité d’achat</small>
          <strong>{lot.purchaseQuality ? PURCHASE_QUALITY_LABELS[lot.purchaseQuality] : '—'}</strong>
        </span>
      </div>
      <div className="lot-summary-suppliers">
        <small>{suppliers.length > 1 ? 'Fournisseurs impliqués' : 'Fournisseur'}</small>
        <div className="inline-actions">
          {composition.loading && suppliers.length === 0
            ? <span className="muted" style={{ fontSize: 12 }}>Chargement…</span>
            : suppliers.map(supplier => <Badge key={supplier} tone="brand">{supplier}</Badge>)}
        </div>
        {composition.data && composition.data.origins.length > 0 && (
          <ul className="lot-summary-origins">
            {composition.data.origins.map(origin => (
              <li key={`${origin.purchaseId}-${origin.quality}-${origin.pieces}`}>
                {origin.purchaseId} · {origin.supplier} · {origin.pieces} peaux
                {origin.kilograms > 0 ? ` · ${decimal(origin.kilograms)} kg` : ''}
              </li>
            ))}
          </ul>
        )}
      </div>
    </div>
  )
}

function StartForm({ busyLots, pendingSheets, onOpenSheet, onStarted }: {
  /** Lots déjà engagés dans un traitement : leur étape en cours attend ses résultats. */
  busyLots: Set<string>
  pendingSheets: TreatmentSheet[]
  onOpenSheet: (sheet: TreatmentSheet) => void
  onStarted: () => void
}) {
  const { lots, chemicals, loading, reload } = useWorkspace()
  const { notify } = useToast()

  // Un lot dont le foulon tourne n'accepte que la saisie de ses résultats, pas une nouvelle étape.
  // Un lot dont le foulon tourne n'accepte que la saisie de ses résultats.
  // Un lot fini reste lançable : la finition se répète autant que nécessaire.
  const openLots = useMemo(
    () => lots.filter(lot => lot.status !== 'VENDU' && !busyLots.has(lot.id)),
    [lots, busyLots],
  )
  const [lotId, setLotId] = useState('')
  const lot = openLots.find(item => item.id === lotId) ?? openLots[0]
  const stage: TreatmentStage = lot ? NEXT_STAGE[lot.status] ?? 'RIVIERE' : 'RIVIERE'

  const [startedAt, setStartedAt] = useState(() => toDateTimeLocal(new Date()))
  const [durationMinutes, setDurationMinutes] = useState(60)
  const [operatorName, setOperatorName] = useState('Équipe production')
  const [drumNumber, setDrumNumber] = useState('')
  const [toolName, setToolName] = useState('')
  const [inputKilograms, setInputKilograms] = useState('')
  const [inputPieces, setInputPieces] = useState('')
  const [waterVolumeLitres, setWaterVolumeLitres] = useState('0')
  const [temperatureStartC, setTemperatureStartC] = useState('')
  const [phStart, setPhStart] = useState('')
  const [notes, setNotes] = useState('')
  const [usages, setUsages] = useState<Array<{ chemicalId: string; quantity: string }>>([])

  useEffect(() => {
    if (!lot) return
    setDrumNumber(lot.drumNumber ?? '')
    setInputKilograms(String(lot.receivedWeightKg ?? ''))
    setInputPieces(String(availableAtStage(lot, stage)))
    setUsages([])
    // Réinitialiser sur la seule identité du lot : réagir aux autres champs écraserait la saisie en cours.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [lot?.id, lot?.status])

  const expectedEnd = useMemo(() => {
    const start = new Date(startedAt)
    return Number.isFinite(start.getTime()) && durationMinutes > 0
      ? formatDateTime(new Date(start.getTime() + durationMinutes * 60000).toISOString())
      : '—'
  }, [startedAt, durationMinutes])

  const optionalNumber = (value: string) => (value.trim() === '' ? undefined : Number(value))

  const { busy, formError, errorFor, submit } = useSubmit(async () => {
    if (!lot) return
    const sheet = await erpApi.startTreatment(lot.id, {
      stage,
      startedAt,
      durationMinutes,
      operatorName: operatorName.trim(),
      drumNumber: usesDrum(stage) ? drumNumber.trim() : undefined,
      toolName: usesDrum(stage) ? undefined : toolName.trim(),
      inputKilograms: Number(inputKilograms),
      inputPieces: Number(inputPieces),
      waterVolumeLitres: Number(waterVolumeLitres),
      temperatureStartC: optionalNumber(temperatureStartC),
      phStart: optionalNumber(phStart),
      notes: notes.trim(),
      chemicalUsages: usages
        .filter(usage => usage.chemicalId && Number(usage.quantity) > 0)
        .map(usage => ({ chemicalId: usage.chemicalId, quantity: Number(usage.quantity) })),
    })
    setNotes('')
    await reload()
    onStarted()
    notify(`${STAGE_LABELS[stage]} lancée pour ${lot.id}. Fiche prête à imprimer.`)
    window.open(erpApi.sheetPdfUrl(sheet.id), '_blank', 'noopener')
  }, 'Échec du lancement du traitement.')

  if (loading) return <Card><LoadingBlock rows={5} /></Card>
  if (!lot) {
    const waiting = pendingSheets.length > 0
    return (
      <Card>
        <div className="card-body">
          <EmptyState
            title={waiting ? 'Aucun lot à lancer' : 'Aucun lot disponible'}
            description={waiting
              ? 'Chaque lot en production attend les résultats de son étape en cours. Ouvrez une fiche ci-dessus pour les saisir.'
              : 'Tous les lots sont terminés ou vendus. Composez un lot depuis la mise en lots.'}
          />
          {waiting && (
            <div className="inline-actions" style={{ justifyContent: 'center' }}>
              <button
                type="button" className="btn btn-primary btn-sm"
                onClick={() => onOpenSheet(pendingSheets[0])}
              >
                Saisir les résultats de {pendingSheets[0].lotId}
              </button>
            </div>
          )}
        </div>
      </Card>
    )
  }

  const available = availableAtStage(lot, stage)

  return (
    <Card>
      <CardHeader
        eyebrow="Nouvelle fiche" title={`Lancer : ${STAGE_LABELS[stage]}`}
        description="La fiche est enregistrée et imprimée dès le lancement ; les résultats se saisissent à la fin du foulon."
        actions={<Badge tone="brand">{available} peaux disponibles</Badge>}
      />
      <Form onSubmit={submit}>
        <FormSection title="Lot et opérateur" description="L’étape est imposée par l’avancement du lot.">
          <FormGrid cols={3}>
            <Field label="Lot" required>
              <Select value={lot.id} onChange={event => setLotId(event.target.value)}>
                {openLots.map(item => (
                  <option key={item.id} value={item.id}>{item.id} · {HIDE_KIND_LABELS[item.hideKind]}</option>
                ))}
              </Select>
            </Field>
            <Field label="Étape">
              <ReadOnlyValue>{STAGE_LABELS[stage]}</ReadOnlyValue>
            </Field>
            <Field label="Opérateur" required error={errorFor('operatorName')}>
              <input required value={operatorName} onChange={event => setOperatorName(event.target.value)} />
            </Field>
          </FormGrid>
          <LotSummary lot={lot} />
        </FormSection>

        <FormSection
          title="Durée du foulon"
          description="De quelques minutes à plusieurs jours. La fin prévue déclenche la notification de saisie des résultats."
        >
          <FormGrid cols={2}>
            <Field label="Début" required error={errorFor('startedAt')}>
              <input required type="datetime-local" value={startedAt} onChange={event => setStartedAt(event.target.value)} />
            </Field>
            <Field label="Fin prévue">
              <ReadOnlyValue>{expectedEnd}</ReadOnlyValue>
            </Field>
          </FormGrid>
          <DurationInput minutes={durationMinutes} onChange={setDurationMinutes} error={errorFor('durationMinutes')} />
        </FormSection>

        <FormSection title="Paramètres d’entrée">
          <FormGrid cols={4}>
            {usesDrum(stage) ? (
              <Field label="Foulon" required error={errorFor('drumNumber')}>
                <input required value={drumNumber} onChange={event => setDrumNumber(event.target.value)} />
              </Field>
            ) : (
              <Field label="Outil utilisé" required error={errorFor('toolName')}>
                <input
                  required value={toolName} placeholder="Ponceuse, presse, pistolet…"
                  onChange={event => setToolName(event.target.value)}
                />
              </Field>
            )}
            <Field label="Poids traité (kg)" required error={errorFor('inputKilograms')}>
              <input
                required type="number" min="0.001" step="any" value={inputKilograms}
                onChange={event => setInputKilograms(event.target.value)}
              />
            </Field>
            <Field label="Peaux en entrée" required error={errorFor('inputPieces')}>
              <input
                required type="number" min="1" value={inputPieces}
                onChange={event => setInputPieces(event.target.value)}
              />
            </Field>
            <Field label="Eau (L)" error={errorFor('waterVolumeLitres')}>
              <input
                type="number" min="0" step="any" value={waterVolumeLitres}
                onChange={event => setWaterVolumeLitres(event.target.value)}
              />
            </Field>
          </FormGrid>
          <FormGrid cols={2}>
            <Field label="Température début (°C)">
              <input type="number" step="any" placeholder="—" value={temperatureStartC} onChange={event => setTemperatureStartC(event.target.value)} />
            </Field>
            <Field label="pH début">
              <input type="number" step="any" placeholder="—" value={phStart} onChange={event => setPhStart(event.target.value)} />
            </Field>
          </FormGrid>
        </FormSection>

        <FormSection
          title="Produits chimiques"
          description="Versés au foulon au lancement : les quantités sont déduites du stock immédiatement."
          aside={
            <button
              type="button" className="btn btn-secondary btn-sm"
              onClick={() => setUsages([...usages, { chemicalId: '', quantity: '' }])}
            >
              <Icon name="plus" size={14} /> Ajouter
            </button>
          }
        >
          {usages.length === 0 && <p className="repeat-empty">Aucun produit chimique ajouté à ce traitement.</p>}
          {usages.map((usage, index) => (
            <div className="repeat-row usage" key={index}>
              <label className="field">
                <Select
                  aria-label="Produit chimique" value={usage.chemicalId}
                  onChange={event => setUsages(usages.map((item, position) =>
                    position === index ? { ...item, chemicalId: event.target.value } : item))}
                >
                  <option value="">Choisir un produit</option>
                  {chemicals.map(chemical => (
                    <option key={chemical.id} value={chemical.id}>
                      {chemical.name} · {chemical.stock} {chemical.unit}
                    </option>
                  ))}
                </Select>
              </label>
              <label className="field">
                <input
                  aria-label="Quantité" type="number" min="0.001" step="any" placeholder="Quantité"
                  value={usage.quantity}
                  onChange={event => setUsages(usages.map((item, position) =>
                    position === index ? { ...item, quantity: event.target.value } : item))}
                />
              </label>
              <button
                type="button" className="btn btn-ghost btn-icon" aria-label="Retirer ce produit"
                onClick={() => setUsages(usages.filter((_, position) => position !== index))}
              >
                <Icon name="close" size={14} />
              </button>
            </div>
          ))}
        </FormSection>

        <FormSection title="Notes">
          <Field label="Observations" hint="Facultatif : consigne de conduite du foulon.">
            <textarea rows={3} value={notes} onChange={event => setNotes(event.target.value)} />
          </Field>
        </FormSection>

        {formError && <FormAlert message={formError} />}

        <FormFooter note={`Durée programmée : ${humanDuration(durationMinutes)}`}>
          <button className="btn btn-primary" disabled={busy}>
            {busy ? 'Lancement…' : 'Enregistrer la fiche et imprimer'}
          </button>
        </FormFooter>
      </Form>
    </Card>
  )
}

function ResultsForm({ sheet, onClose, onRecorded }: {
  sheet: TreatmentSheet; onClose: () => void; onRecorded: () => void
}) {
  const { notify } = useToast()
  const { lots, reload } = useWorkspace()
  const isRiviere = sheet.stage === 'RIVIERE'

  // Aux étapes de transfert, la surface d'entrée est celle héritée de l'étape précédente.
  const lot = lots.find(item => item.id === sheet.lotId)
  const incoming = useMemo(() => (lot ? sourceBalances(lot, sheet.stage) : []), [lot, sheet.stage])

  const [outputPieces, setOutputPieces] = useState(String(sheet.inputPieces))
  const [wastePieces, setWastePieces] = useState('0')
  const [temperatureEndC, setTemperatureEndC] = useState('')
  const [phEnd, setPhEnd] = useState('')
  const [completedAt, setCompletedAt] = useState(() => toDateTimeLocal(new Date()))
  const [notes, setNotes] = useState('')
  const [qualityOutputs, setQualityOutputs] = useState<Record<QualityGrade, { pieces: string; measure: string }>>({
    ABC: { pieces: '0', measure: '0' },
    D: { pieces: '0', measure: '0' },
    E: { pieces: '0', measure: '0' },
  })

  const [transferSurfaces, setTransferSurfaces] = useState<Record<string, string>>({})
  useEffect(() => {
    if (incoming.length === 0) return
    setTransferSurfaces(Object.fromEntries(incoming.map(balance => [balance.quality, String(balance.squareFeet)])))
  }, [incoming])

  const optionalNumber = (value: string) => (value.trim() === '' ? undefined : Number(value))
  const distributed = QUALITY_GRADES.reduce((total, quality) => total + (Number(qualityOutputs[quality].pieces) || 0), 0)
  const rivierSurface = QUALITY_GRADES.reduce(
    (total, quality) => total + (Number(qualityOutputs[quality].measure) || 0), 0)
  const incomingSurface = incoming.reduce((total, balance) => total + balance.squareFeet, 0)
  const outgoingSurface = incoming.reduce((total, balance) => total + (Number(transferSurfaces[balance.quality]) || 0), 0)
  const balanced = Number(outputPieces) + Number(wastePieces) === sheet.inputPieces

  const { busy, formError, errorFor, submit } = useSubmit(async () => {
    await erpApi.recordResults(sheet.id, {
      outputPieces: Number(outputPieces),
      wastePieces: Number(wastePieces),
      temperatureEndC: optionalNumber(temperatureEndC),
      phEnd: optionalNumber(phEnd),
      completedAt,
      notes: notes.trim(),
      qualityOutputs: isRiviere
        ? QUALITY_GRADES
          .map(quality => ({
            quality,
            pieces: Number(qualityOutputs[quality].pieces) || 0,
            kilograms: 0,
            squareFeet: Number(qualityOutputs[quality].measure) || 0,
          }))
          .filter(output => output.pieces > 0 || output.squareFeet > 0)
        : incoming.map(balance => ({
          quality: balance.quality,
          pieces: balance.pieces,
          kilograms: 0,
          squareFeet: Number(transferSurfaces[balance.quality]) || 0,
        })),
    })
    await reload()
    onRecorded()
    notify(`${sheet.stageLabel} terminée pour ${sheet.lotId}. Dossier du lot prêt à imprimer.`)
    // Le dossier accompagne physiquement le lot : il est réimprimé à chaque étape franchie.
    window.open(erpApi.lotDossierUrl(sheet.lotId), '_blank', 'noopener')
  }, 'Échec de l’enregistrement des résultats.')

  return (
    <Card>
      <CardHeader
        eyebrow="Résultats" title={`${sheet.stageLabel} · ${sheet.lotId}`}
        description="Complétez la fiche ouverte au lancement du foulon."
        actions={
          <div className="inline-actions">
            <a className="btn btn-secondary btn-sm" href={erpApi.sheetPdfUrl(sheet.id)} target="_blank" rel="noreferrer">
              Fiche PDF
            </a>
            <a className="btn btn-secondary btn-sm" href={erpApi.lotDossierUrl(sheet.lotId)} target="_blank" rel="noreferrer">
              Dossier du lot
            </a>
            <button type="button" className="btn btn-ghost btn-sm" onClick={onClose}>Fermer</button>
          </div>
        }
      />
      <Form onSubmit={submit}>
        <FormSection title="Rappel de la fiche">
          <dl className="readonly-grid">
            <dt>{sheet.drumNumber ? 'Foulon' : 'Outil'}</dt>
            <dd>{sheet.drumNumber ?? sheet.toolName ?? '—'}</dd>
            <dt>Opérateur</dt><dd>{sheet.operatorName}</dd>
            <dt>Début</dt><dd>{formatDateTime(sheet.startedAt)}</dd>
            <dt>Fin prévue</dt><dd>{formatDateTime(sheet.expectedEndAt)} ({humanDuration(sheet.treatmentMinutes)})</dd>
            <dt>Entrée</dt><dd>{sheet.inputPieces} peaux · {decimal(sheet.inputKilograms)} kg</dd>
            {sheet.chemicalUsages.length > 0 && (
              <>
                <dt>Chimie</dt>
                <dd>{sheet.chemicalUsages.map(usage => `${usage.chemicalName} ${decimal(usage.quantity)} ${usage.unit}`).join(' · ')}</dd>
              </>
            )}
          </dl>
        </FormSection>

        <FormSection title="Sortie du foulon" description="Sortie et pertes doivent correspondre exactement à l’entrée.">
          <FormGrid cols={4}>
            <Field
              label="Peaux en sortie" required error={errorFor('outputPieces')}
              hint={balanced ? undefined : `Sortie + pertes ≠ ${sheet.inputPieces}`}
            >
              <input required type="number" min="0" value={outputPieces} onChange={event => setOutputPieces(event.target.value)} />
            </Field>
            <Field label="Pertes" error={errorFor('wastePieces')}>
              <input type="number" min="0" value={wastePieces} onChange={event => setWastePieces(event.target.value)} />
            </Field>
            <Field label="Température fin (°C)">
              <input type="number" step="any" placeholder="—" value={temperatureEndC} onChange={event => setTemperatureEndC(event.target.value)} />
            </Field>
            <Field label="pH fin">
              <input type="number" step="any" placeholder="—" value={phEnd} onChange={event => setPhEnd(event.target.value)} />
            </Field>
          </FormGrid>
          <FormGrid cols={2}>
            <Field label="Fin réelle" hint="Par défaut, l’heure de saisie.">
              <input type="datetime-local" value={completedAt} onChange={event => setCompletedAt(event.target.value)} />
            </Field>
          </FormGrid>
        </FormSection>

        {isRiviere && (
          <FormSection
            title="Qualité de sortie"
            description="Répartir la sortie en ABC, D et E. Le nombre de peaux et la surface sont deux quantités distinctes : la surface se mesure, elle ne se déduit pas du nombre de peaux."
            aside={
              <Badge tone={distributed === Number(outputPieces) ? 'success' : 'warning'}>
                {distributed} / {outputPieces || 0} peaux réparties
              </Badge>
            }
          >
            <div className="repeat-head quality">
              <span />
              <span>Peaux</span>
              <span>Surface mesurée (pi²)</span>
            </div>
            {QUALITY_GRADES.map(quality => (
              <div className="repeat-row quality" key={quality}>
                <strong>Qualité {quality}</strong>
                <label className="field">
                  <input
                    aria-label={`Peaux qualité ${quality}`} type="number" min="0" step="1" placeholder="0"
                    value={qualityOutputs[quality].pieces}
                    onChange={event => setQualityOutputs({
                      ...qualityOutputs,
                      [quality]: { ...qualityOutputs[quality], pieces: event.target.value },
                    })}
                  />
                </label>
                <label className="field">
                  <input
                    aria-label={`Surface qualité ${quality}`}
                    type="number" min="0" step="any" placeholder="0,00"
                    value={qualityOutputs[quality].measure}
                    onChange={event => setQualityOutputs({
                      ...qualityOutputs,
                      [quality]: { ...qualityOutputs[quality], measure: event.target.value },
                    })}
                  />
                </label>
              </div>
            ))}
            <p className="field-hint">
              Surface totale déclarée : {decimal(rivierSurface)} pi² pour {distributed} peau(x).
            </p>
          </FormSection>
        )}

        {!isRiviere && incoming.length > 0 && (
          <FormSection
            title="Surface de sortie"
            description="La surface d’entrée est reprise de l’étape précédente ; saisissez celle obtenue en sortie."
            aside={
              <Badge tone={outgoingSurface >= incomingSurface ? 'success' : 'warning'}>
                {decimal(incomingSurface)} → {decimal(outgoingSurface)} pi²
              </Badge>
            }
          >
            {incoming.map(balance => (
              <div className="repeat-row transfer" key={balance.quality}>
                <strong>Qualité {balance.quality}</strong>
                <Field label="Entrée (pi²)">
                  <ReadOnlyValue>{decimal(balance.squareFeet)} pi²</ReadOnlyValue>
                </Field>
                <Field label="Sortie (pi²)" required>
                  <input
                    required type="number" min="0.001" step="any" placeholder="pi²"
                    value={transferSurfaces[balance.quality] ?? ''}
                    onChange={event => setTransferSurfaces({
                      ...transferSurfaces,
                      [balance.quality]: event.target.value,
                    })}
                  />
                </Field>
              </div>
            ))}
          </FormSection>
        )}

        <FormSection title="Notes">
          <Field label="Observations de fin" hint="Facultatif : incident, écart constaté.">
            <textarea rows={3} value={notes} onChange={event => setNotes(event.target.value)} />
          </Field>
        </FormSection>

        {formError && <FormAlert message={formError} />}

        <FormFooter note={`Étape suivante débloquée après enregistrement`}>
          <button type="button" className="btn btn-secondary" onClick={onClose}>Plus tard</button>
          <button className="btn btn-primary" disabled={busy}>
            {busy ? 'Enregistrement…' : 'Enregistrer les résultats'}
          </button>
        </FormFooter>
      </Form>
    </Card>
  )
}

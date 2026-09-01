import { useEffect, useMemo, useState } from 'react'
import type { FormEvent } from 'react'
import { Badge, Card, CardHeader, EmptyState, Field, LoadingBlock } from '../../components/ui'
import { Icon } from '../../components/Icon'
import { useToast } from '../../app/ToastContext'
import { useWorkspace } from '../../app/WorkspaceContext'
import { erpApi } from '../../lib/api'
import { toDateTimeLocal } from '../../lib/format'
import { HIDE_KIND_LABELS, QUALITY_GRADES, STAGE_LABELS } from '../../types/domain'
import type { Lot, ProductStage, QualityGrade, TreatmentStage } from '../../types/domain'

/** Une étape n'est saisissable que dans l'ordre Rivière → Routanage → Finition. */
const NEXT_STAGE: Record<string, TreatmentStage> = {
  RECU: 'RIVIERE', RIVIERE: 'ROUTANAGE', ROUTANAGE: 'FINITION',
}

const emptyQualityOutputs = (): Record<QualityGrade, { pieces: string; kilograms: string }> => ({
  ABC: { pieces: '0', kilograms: '0' },
  D: { pieces: '0', kilograms: '0' },
  E: { pieces: '0', kilograms: '0' },
})

/** Étape dont provient la matière consommée par le traitement. */
const SOURCE_STAGE: Record<TreatmentStage, ProductStage | null> = {
  RIVIERE: null, // les peaux brutes reçues, pas encore de solde qualité
  ROUTANAGE: 'RIVIERE',
  FINITION: 'ROUTANAGE',
}

const availableAtStage = (lot: Lot, stage: TreatmentStage) => {
  const source = SOURCE_STAGE[stage]
  return source === null
    ? lot.receivedPieces
    : lot.balances.filter(balance => balance.stage === source).reduce((total, balance) => total + balance.pieces, 0)
}

export function ProductionPage() {
  const { lots, chemicals, loading, reload } = useWorkspace()
  const { notify } = useToast()

  const openLots = useMemo(() => lots.filter(lot => lot.status !== 'FINI' && lot.status !== 'VENDU'), [lots])
  const [lotId, setLotId] = useState('')
  const lot = openLots.find(item => item.id === lotId) ?? openLots[0]
  const stage: TreatmentStage = lot ? NEXT_STAGE[lot.status] ?? 'RIVIERE' : 'RIVIERE'
  const isRiviere = stage === 'RIVIERE'

  const [startedAt, setStartedAt] = useState(() => toDateTimeLocal(new Date(Date.now() - 3600000)))
  const [durationMinutes, setDurationMinutes] = useState('60')
  const [operatorName, setOperatorName] = useState('Équipe production')
  const [drumNumber, setDrumNumber] = useState('')
  const [inputKilograms, setInputKilograms] = useState('')
  const [inputPieces, setInputPieces] = useState('')
  const [outputPieces, setOutputPieces] = useState('')
  const [wastePieces, setWastePieces] = useState('0')
  const [waterVolumeLitres, setWaterVolumeLitres] = useState('0')
  const [temperatureStartC, setTemperatureStartC] = useState('')
  const [temperatureEndC, setTemperatureEndC] = useState('')
  const [phStart, setPhStart] = useState('')
  const [phEnd, setPhEnd] = useState('')
  const [notes, setNotes] = useState('')
  const [usages, setUsages] = useState<Array<{ chemicalId: string; quantity: string }>>([])
  const [qualityOutputs, setQualityOutputs] = useState(emptyQualityOutputs)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  // Les valeurs par défaut suivent le lot sélectionné et l'étape qu'il doit franchir.
  useEffect(() => {
    if (!lot) return
    const pieces = availableAtStage(lot, stage)
    setDrumNumber(lot.drumNumber ?? '')
    setInputKilograms(String(lot.receivedWeightKg ?? ''))
    setInputPieces(String(pieces))
    setOutputPieces(String(pieces))
    setWastePieces('0')
    setUsages([])
    setQualityOutputs(emptyQualityOutputs())
    setError('')
    // Réinitialiser sur la seule identité du lot : réagir aux autres champs écraserait la saisie en cours.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [lot?.id, lot?.status])

  const completedAt = useMemo(() => {
    const start = new Date(startedAt)
    const minutes = Number(durationMinutes)
    return Number.isFinite(start.getTime()) && minutes > 0
      ? toDateTimeLocal(new Date(start.getTime() + minutes * 60000)).replace('T', ' à ')
      : '—'
  }, [startedAt, durationMinutes])

  const optionalNumber = (value: string) => (value.trim() === '' ? undefined : Number(value))

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    if (!lot) return
    setBusy(true)
    setError('')
    try {
      await erpApi.completeTreatment(lot.id, {
        stage,
        startedAt,
        durationMinutes: Number(durationMinutes),
        operatorName: operatorName.trim(),
        drumNumber: drumNumber.trim(),
        inputKilograms: Number(inputKilograms),
        inputPieces: Number(inputPieces),
        outputPieces: Number(outputPieces),
        wastePieces: Number(wastePieces),
        waterVolumeLitres: Number(waterVolumeLitres),
        temperatureStartC: optionalNumber(temperatureStartC),
        temperatureEndC: optionalNumber(temperatureEndC),
        phStart: optionalNumber(phStart),
        phEnd: optionalNumber(phEnd),
        notes: notes.trim(),
        chemicalUsages: usages
          .filter(usage => usage.chemicalId && Number(usage.quantity) > 0)
          .map(usage => ({ chemicalId: usage.chemicalId, quantity: Number(usage.quantity) })),
        qualityOutputs: isRiviere
          ? QUALITY_GRADES
            .map(quality => ({
              quality,
              pieces: Number(qualityOutputs[quality].pieces) || 0,
              kilograms: Number(qualityOutputs[quality].kilograms) || 0,
              squareFeet: 0,
            }))
            .filter(output => output.pieces > 0 || output.kilograms > 0)
          : [],
      })
      await reload()
      notify(`${STAGE_LABELS[stage]} enregistrée pour ${lot.id}.`)
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Échec du traitement.')
    } finally {
      setBusy(false)
    }
  }

  if (loading) return <Card><LoadingBlock rows={5} /></Card>
  if (!lot) {
    return (
      <Card>
        <div className="card-body">
          <EmptyState
            title="Aucun lot en cours"
            description="Tous les lots sont terminés ou vendus. Un nouvel achat créera le prochain lot à traiter."
          />
        </div>
      </Card>
    )
  }

  const distributed = QUALITY_GRADES.reduce((total, quality) => total + (Number(qualityOutputs[quality].pieces) || 0), 0)

  return (
    <Card>
      <CardHeader
        eyebrow="Atelier" title={`Enregistrer : ${STAGE_LABELS[stage]}`}
        description="Saisissez le début et la durée ; la fin du traitement est calculée automatiquement."
        actions={<Badge tone="brand">{availableAtStage(lot, stage)} peaux disponibles</Badge>}
      />
      <form className="form card-body" onSubmit={submit}>
        <div className="field-row cols-3">
          <Field label="Lot">
            <select value={lot.id} onChange={event => setLotId(event.target.value)}>
              {openLots.map(item => (
                <option key={item.id} value={item.id}>
                  {item.id} · {HIDE_KIND_LABELS[item.hideKind]}
                </option>
              ))}
            </select>
          </Field>
          <Field label="Étape" hint="Imposée par l’avancement du lot.">
            <input value={STAGE_LABELS[stage]} disabled readOnly />
          </Field>
          <Field label="Opérateur">
            <input required value={operatorName} onChange={event => setOperatorName(event.target.value)} />
          </Field>
        </div>

        <div className="field-row cols-3">
          <Field label="Début">
            <input required type="datetime-local" value={startedAt} onChange={event => setStartedAt(event.target.value)} />
          </Field>
          <Field label="Durée (minutes)">
            <input
              required type="number" min="1" step="1" value={durationMinutes}
              onChange={event => setDurationMinutes(event.target.value)}
            />
          </Field>
          <Field label="Fin calculée">
            <input value={completedAt} disabled readOnly />
          </Field>
        </div>

        <div className="field-row cols-4">
          <Field label="Foulon">
            <input required value={drumNumber} onChange={event => setDrumNumber(event.target.value)} />
          </Field>
          <Field label="Poids traité (kg)">
            <input
              required type="number" min="0.001" step="any" value={inputKilograms}
              onChange={event => setInputKilograms(event.target.value)}
            />
          </Field>
          <Field label="Entrée (peaux)">
            <input
              required type="number" min="1" value={inputPieces}
              onChange={event => setInputPieces(event.target.value)}
            />
          </Field>
          <Field label="Sortie (peaux)">
            <input
              required type="number" min="0" value={outputPieces}
              onChange={event => setOutputPieces(event.target.value)}
            />
          </Field>
        </div>

        <div className="field-row cols-4">
          <Field label="Pertes (peaux)" hint="Sortie + pertes doivent égaler l’entrée.">
            <input type="number" min="0" value={wastePieces} onChange={event => setWastePieces(event.target.value)} />
          </Field>
          <Field label="Eau (L)">
            <input
              type="number" min="0" step="0.1" value={waterVolumeLitres}
              onChange={event => setWaterVolumeLitres(event.target.value)}
            />
          </Field>
          <Field label="Température début (°C)">
            <input type="number" step="0.1" value={temperatureStartC} onChange={event => setTemperatureStartC(event.target.value)} />
          </Field>
          <Field label="Température fin (°C)">
            <input type="number" step="0.1" value={temperatureEndC} onChange={event => setTemperatureEndC(event.target.value)} />
          </Field>
        </div>

        <div className="field-row">
          <Field label="pH début">
            <input type="number" step="0.1" value={phStart} onChange={event => setPhStart(event.target.value)} />
          </Field>
          <Field label="pH fin">
            <input type="number" step="0.1" value={phEnd} onChange={event => setPhEnd(event.target.value)} />
          </Field>
        </div>

        {isRiviere && (
          <div className="fieldset">
            <div className="fieldset-head">
              <div>
                <strong>Classement du Wet Blue</strong>
                <p>Répartir la sortie de Rivière en qualités ABC, D et E.</p>
              </div>
              <Badge tone={distributed === Number(outputPieces) ? 'success' : 'warning'}>
                {distributed} / {outputPieces || 0} peaux réparties
              </Badge>
            </div>
            {QUALITY_GRADES.map(quality => (
              <div className="quality-row" key={quality}>
                <strong>Qualité {quality}</strong>
                <input
                  aria-label={`Peaux qualité ${quality}`} type="number" min="0" step="1" placeholder="Peaux"
                  value={qualityOutputs[quality].pieces}
                  onChange={event => setQualityOutputs({
                    ...qualityOutputs,
                    [quality]: { ...qualityOutputs[quality], pieces: event.target.value },
                  })}
                />
                <input
                  aria-label={`Kilogrammes qualité ${quality}`} type="number" min="0" step="0.1" placeholder="Kg"
                  value={qualityOutputs[quality].kilograms}
                  onChange={event => setQualityOutputs({
                    ...qualityOutputs,
                    [quality]: { ...qualityOutputs[quality], kilograms: event.target.value },
                  })}
                />
              </div>
            ))}
          </div>
        )}

        <div className="fieldset">
          <div className="fieldset-head">
            <div>
              <strong>Produits chimiques utilisés</strong>
              <p>Les quantités saisies sont déduites du stock chimique.</p>
            </div>
            <button
              type="button" className="btn btn-secondary btn-sm"
              onClick={() => setUsages([...usages, { chemicalId: '', quantity: '' }])}
            >
              <Icon name="plus" size={14} /> Ajouter
            </button>
          </div>
          {usages.length === 0 && <p className="field-hint">Aucun produit ajouté pour ce traitement.</p>}
          {usages.map((usage, index) => (
            <div className="usage-row" key={index}>
              <select
                value={usage.chemicalId}
                onChange={event => setUsages(usages.map((item, position) =>
                  position === index ? { ...item, chemicalId: event.target.value } : item))}
              >
                <option value="">Choisir un produit</option>
                {chemicals.map(chemical => (
                  <option key={chemical.id} value={chemical.id}>
                    {chemical.name} · {chemical.stock} {chemical.unit}
                  </option>
                ))}
              </select>
              <input
                type="number" min="0.001" step="0.001" placeholder="Quantité" value={usage.quantity}
                onChange={event => setUsages(usages.map((item, position) =>
                  position === index ? { ...item, quantity: event.target.value } : item))}
              />
              <button
                type="button" className="btn btn-ghost btn-icon" aria-label="Retirer"
                onClick={() => setUsages(usages.filter((_, position) => position !== index))}
              >
                <Icon name="close" size={14} />
              </button>
            </div>
          ))}
        </div>

        <Field label="Notes">
          <textarea rows={3} value={notes} onChange={event => setNotes(event.target.value)} />
        </Field>

        {error && <p className="form-error">{error}</p>}
        <div className="form-actions">
          <button className="btn btn-primary" disabled={busy}>
            {busy ? 'Validation…' : `Enregistrer ${STAGE_LABELS[stage]}`}
          </button>
        </div>
      </form>
    </Card>
  )
}

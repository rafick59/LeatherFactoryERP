import { Icon } from './Icon'

const MAX_DAYS = 31

const range = (count: number) => Array.from({ length: count }, (_, index) => index)

/**
 * Durée de traitement saisie comme un minuteur : jours, heures et minutes réunis
 * dans un seul champ. Les bornes empêchent une saisie incohérente — 90 minutes
 * s'écrivent « 1 h 30 », pas « 0 j 0 h 90 min ».
 */
export function DurationInput({ label = 'Durée', minutes, onChange, error, hint }: {
  label?: string
  minutes: number
  onChange: (minutes: number) => void
  error?: string
  hint?: string
}) {
  const days = Math.min(Math.floor(minutes / 1440), MAX_DAYS)
  const hours = Math.floor((minutes % 1440) / 60)
  const rest = minutes % 60

  const update = (next: { days?: number; hours?: number; rest?: number }) =>
    onChange((next.days ?? days) * 1440 + (next.hours ?? hours) * 60 + (next.rest ?? rest))

  return (
    <div className={error ? 'field field-invalid' : 'field'}>
      <span className="field-label">
        {label}
        <b className="field-required" aria-hidden="true">*</b>
      </span>

      <div className="timer">
        <span className="timer-icon" aria-hidden="true"><Icon name="clock" size={16} /></span>
        <TimerSegment label="jours" value={days} max={MAX_DAYS} onSelect={value => update({ days: value })} />
        <span className="timer-separator" aria-hidden="true">:</span>
        <TimerSegment label="heures" value={hours} max={23} onSelect={value => update({ hours: value })} />
        <span className="timer-separator" aria-hidden="true">:</span>
        <TimerSegment label="minutes" value={rest} max={59} onSelect={value => update({ rest: value })} />
        <span className="timer-total">{humanDuration(minutes)}</span>
      </div>

      {error
        ? <span className="field-error" role="alert"><Icon name="alert" size={12} />{error}</span>
        : hint ? <span className="field-hint">{hint}</span> : null}
    </div>
  )
}

function TimerSegment({ label, value, max, onSelect }: {
  label: string; value: number; max: number; onSelect: (value: number) => void
}) {
  return (
    <span className="timer-segment">
      <select aria-label={label} value={value} onChange={event => onSelect(Number(event.target.value))}>
        {range(max + 1).map(option => (
          <option key={option} value={option}>{String(option).padStart(2, '0')}</option>
        ))}
      </select>
      <small>{label}</small>
    </span>
  )
}

/** « 2 jours 4 h 30 min » plutôt que « 3150 minutes ». */
export function humanDuration(minutes: number) {
  const days = Math.floor(minutes / 1440)
  const hours = Math.floor((minutes % 1440) / 60)
  const rest = minutes % 60
  const parts: string[] = []
  if (days > 0) parts.push(`${days} ${days > 1 ? 'jours' : 'jour'}`)
  if (hours > 0) parts.push(`${hours} h`)
  if (rest > 0 || parts.length === 0) parts.push(`${rest} min`)
  return parts.join(' ')
}

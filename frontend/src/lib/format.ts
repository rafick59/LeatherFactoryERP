const CURRENCY = new Intl.NumberFormat('fr-FR', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
const DECIMAL = new Intl.NumberFormat('fr-FR', { maximumFractionDigits: 3 })
const DATE_TIME = new Intl.DateTimeFormat('fr-FR', { dateStyle: 'short', timeStyle: 'short' })
const DATE = new Intl.DateTimeFormat('fr-FR', { dateStyle: 'medium' })
const MONTH = new Intl.DateTimeFormat('fr-FR', { month: 'short', year: '2-digit' })

export const money = (value: number | null | undefined) => `${CURRENCY.format(value ?? 0)} DT`
export const decimal = (value: number | null | undefined) => DECIMAL.format(value ?? 0)

export const formatDateTime = (value: string | null | undefined) =>
  value ? DATE_TIME.format(new Date(value)) : '—'

export const formatDate = (value: string | null | undefined) =>
  value ? DATE.format(new Date(`${value}`.length === 10 ? `${value}T00:00:00` : value)) : '—'

export const formatMonth = (isoMonth: string) => MONTH.format(new Date(`${isoMonth}-01T00:00:00`))

/** Valeur `datetime-local` correspondant à l'instant fourni, dans le fuseau du navigateur. */
export const toDateTimeLocal = (date: Date) =>
  new Date(date.getTime() - date.getTimezoneOffset() * 60000).toISOString().slice(0, 16)

export const toDateInput = (date: Date) => toDateTimeLocal(date).slice(0, 10)

export const initials = (fullName: string) =>
  fullName.split(/\s+/).filter(Boolean).slice(0, 2).map(part => part[0]).join('').toUpperCase()

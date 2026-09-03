import type {
  AccountingSummary, AppNotification, CatalogEntry, Chemical, Dashboard, Expense, ExpenseInput, LedgerEntry,
  ComposeLotInput, Lot, LotHistory, ProductInventory, ProductStage, Purchase, PurchaseInput,
  LotComposition, QualityGrade, RecordResultsInput, Reception,
  Role, Sale, StartTreatmentInput, TreatmentSheet, User, UserRole,
} from '../types/domain'

const apiBase = import.meta.env.VITE_API_URL ?? '/api'

export class ApiError extends Error {
  readonly status: number
  /** Champ de la requête refusé par la validation serveur, si l'erreur en vise un. */
  readonly field?: string
  constructor(message: string, status: number, field?: string) {
    super(message)
    this.status = status
    this.field = field
  }
}

async function request<T>(path: string, options?: RequestInit): Promise<T> {
  const response = await fetch(`${apiBase}${path}`, {
    ...options,
    credentials: 'include',
    headers: { 'Content-Type': 'application/json', ...(options?.headers ?? {}) },
  })
  const text = await response.text()
  let data: unknown = null
  if (text) {
    try { data = JSON.parse(text) } catch { data = { message: text } }
  }
  if (!response.ok) {
    const body = data as { message?: string; field?: string } | null
    throw new ApiError(body?.message ?? `Erreur API ${response.status}.`, response.status, body?.field)
  }
  return data as T
}

const query = (params: Record<string, string | undefined>) => {
  const search = new URLSearchParams()
  Object.entries(params).forEach(([key, value]) => { if (value) search.set(key, value) })
  const serialized = search.toString()
  return serialized ? `?${serialized}` : ''
}

export const erpApi = {
  login: (username: string, password: string) =>
    request<{ user: User }>('/login', { method: 'POST', body: JSON.stringify({ username, password }) }),
  me: () => request<{ user: User }>('/me'),
  logout: () => request<void>('/logout', { method: 'POST' }),
  updateProfile: (payload: { address: string; phone: string }) =>
    request<User>('/profile', { method: 'PUT', body: JSON.stringify(payload) }),
  changeOwnPassword: (payload: { currentPassword: string; newPassword: string }) =>
    request<User>('/profile/password', { method: 'PUT', body: JSON.stringify(payload) }),

  users: () => request<User[]>('/users'),
  roles: () => request<Role[]>('/users/roles'),
  createUser: (payload: {
    username: string; fullName: string; password: string; role: UserRole
    cin: string; address: string; phone: string; active: boolean
  }) => request<User>('/users', { method: 'POST', body: JSON.stringify(payload) }),
  updateUser: (id: string, payload: { address: string; phone: string; role: UserRole; active: boolean }) =>
    request<User>(`/users/${id}`, { method: 'PUT', body: JSON.stringify(payload) }),
  resetUserPassword: (id: string, password: string) =>
    request<User>(`/users/${id}/password`, { method: 'PUT', body: JSON.stringify({ password }) }),

  dashboard: () => request<Dashboard>('/dashboard'),
  notifications: () => request<AppNotification[]>('/notifications'),
  markNotificationRead: (id: string) =>
    request<void>(`/notifications/${encodeURIComponent(id)}/read`, { method: 'POST' }),
  markAllNotificationsRead: () => request<void>('/notifications/read', { method: 'POST' }),

  lots: () => request<Lot[]>('/lots'),
  lotHistory: (id: string) => request<LotHistory>(`/lots/${id}/history`),
  lotComposition: (id: string) => request<LotComposition>(`/lots/${id}/composition`),
  startTreatment: (lotId: string, payload: StartTreatmentInput) =>
    request<TreatmentSheet>(`/lots/${lotId}/treatments`, { method: 'POST', body: JSON.stringify(payload) }),
  pendingSheets: () => request<TreatmentSheet[]>('/treatments/pending'),
  treatmentSheet: (id: string) => request<TreatmentSheet>(`/treatments/${id}`),
  recordResults: (id: string, payload: RecordResultsInput) =>
    request<TreatmentSheet>(`/treatments/${id}/results`, { method: 'PUT', body: JSON.stringify(payload) }),
  sheetPdfUrl: (id: string) => `${apiBase}/treatments/${id}/sheet.pdf`,
  lotDossierUrl: (lotId: string) => `${apiBase}/lots/${lotId}/dossier.pdf`,

  products: () => request<ProductInventory[]>('/products'),
  chemicals: () => request<Chemical[]>('/chemicals'),
  chemicalCatalog: () => request<CatalogEntry[]>('/chemicals/catalog'),
  createChemical: (name: string) =>
    request<Chemical>('/chemicals', { method: 'POST', body: JSON.stringify({ name }) }),
  addChemicalStock: (chemicalId: string, quantity: number, reason: string) =>
    request<Chemical>(`/chemicals/${chemicalId}/stock`, { method: 'POST', body: JSON.stringify({ quantity, reason }) }),

  purchases: () => request<Purchase[]>('/purchases'),
  createPurchase: (payload: PurchaseInput) =>
    request<Purchase>('/purchases', { method: 'POST', body: JSON.stringify(payload) }),

  receptions: () => request<Reception[]>('/receptions'),
  composeLot: (payload: ComposeLotInput) =>
    request<Lot>('/lots', { method: 'POST', body: JSON.stringify(payload) }),

  sales: () => request<Sale[]>('/sales'),
  createSale: (payload: {
    lotId: string; client: string; stage: ProductStage; quality: QualityGrade; quantity: number; unitPrice: number
  }) => request<Sale>('/sales', { method: 'POST', body: JSON.stringify(payload) }),

  accountingSummary: (from?: string, to?: string) =>
    request<AccountingSummary>(`/accounting/summary${query({ from, to })}`),
  ledger: (from?: string, to?: string) => request<LedgerEntry[]>(`/accounting/ledger${query({ from, to })}`),
  expenses: (from?: string, to?: string) => request<Expense[]>(`/accounting/expenses${query({ from, to })}`),
  createExpense: (payload: ExpenseInput) =>
    request<Expense>('/accounting/expenses', { method: 'POST', body: JSON.stringify(payload) }),
  deleteExpense: (id: string) => request<void>(`/accounting/expenses/${id}`, { method: 'DELETE' }),
}

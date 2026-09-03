export const HIDE_KINDS = ['BOVIN', 'OVIN', 'CAPRIN'] as const
export type HideKind = typeof HIDE_KINDS[number]
export const HIDE_KIND_LABELS: Record<HideKind, string> = { BOVIN: 'Bovin', OVIN: 'Ovin', CAPRIN: 'Caprin' }

export const QUALITY_GRADES = ['ABC', 'D', 'E'] as const
export type QualityGrade = typeof QUALITY_GRADES[number]

export const PURCHASE_QUALITIES = ['PREMIER', 'DEUXIEME', 'ECART'] as const
export type PurchaseQuality = typeof PURCHASE_QUALITIES[number]
export const PURCHASE_QUALITY_LABELS: Record<PurchaseQuality, string> = { PREMIER: '1ère', DEUXIEME: '2ème', ECART: 'Écart' }

export const PRODUCT_STAGES = ['RIVIERE', 'ROUTANAGE', 'FINITION'] as const
export type ProductStage = typeof PRODUCT_STAGES[number]
export type TreatmentStage = ProductStage
export const TREATMENT_STAGES = PRODUCT_STAGES
export const STAGE_LABELS: Record<ProductStage, string> = { RIVIERE: 'Rivière', ROUTANAGE: 'Routanage', FINITION: 'Finition' }

export const PRODUCT_TYPES = ['WET_BLUE', 'CUIR_ROUTANE', 'CUIR_FINI'] as const
export type ProductType = typeof PRODUCT_TYPES[number]
export const PRODUCT_TYPE_LABELS: Record<ProductType, string> = { WET_BLUE: 'Wet Blue', CUIR_ROUTANE: 'Cuir routané', CUIR_FINI: 'Cuir fini' }

export const LOT_STATUSES = ['RECU', 'RIVIERE', 'ROUTANAGE', 'FINI', 'VENDU'] as const
export type LotStatus = typeof LOT_STATUSES[number]
export const LOT_STATUS_LABELS: Record<LotStatus, string> = { RECU: 'Reçu', RIVIERE: 'Rivière', ROUTANAGE: 'Routanage', FINI: 'Produit fini', VENDU: 'Vendu' }

export const SALE_UNITS = ['kg', 'piece', 'douzaine', 'pied_carre'] as const
export type SaleUnit = typeof SALE_UNITS[number]
export const SALE_UNIT_LABELS: Record<SaleUnit, string> = { kg: 'kg', piece: 'pièce', douzaine: 'douzaine', pied_carre: 'pi²' }

export const USER_ROLES = ['ADMINISTRATEUR', 'RESPONSABLE_PRODUCTION', 'COMPTABLE'] as const
export type UserRole = typeof USER_ROLES[number]
export const USER_ROLE_LABELS: Record<UserRole, string> = {
  ADMINISTRATEUR: 'Administrateur',
  RESPONSABLE_PRODUCTION: 'Responsable production',
  COMPTABLE: 'Comptable',
}
export const USER_ROLE_DESCRIPTIONS: Record<UserRole, string> = {
  ADMINISTRATEUR: 'Direction — accès complet à l’usine et au siège administratif.',
  RESPONSABLE_PRODUCTION: 'Usine — production et stocks, sans donnée commerciale ni financière.',
  COMPTABLE: 'Siège — achats, ventes et comptabilité, sans saisie de production.',
}

export const PERMISSIONS = [
  'DASHBOARD_VIEW', 'DASHBOARD_FINANCE',
  'PURCHASES_VIEW', 'PURCHASES_MANAGE',
  'LOTS_VIEW', 'LOTS_COMPOSE', 'PRODUCTION_MANAGE',
  'STOCK_VIEW', 'STOCK_CHEMICALS_MANAGE',
  'SALES_VIEW', 'SALES_MANAGE',
  'ACCOUNTING_VIEW', 'ACCOUNTING_MANAGE',
  'USERS_MANAGE',
] as const
export type Permission = typeof PERMISSIONS[number]
export const PERMISSION_LABELS: Record<Permission, string> = {
  DASHBOARD_VIEW: 'Tableau de bord',
  DASHBOARD_FINANCE: 'Indicateurs financiers',
  PURCHASES_VIEW: 'Consulter les achats',
  PURCHASES_MANAGE: 'Enregistrer un achat',
  LOTS_VIEW: 'Lots et traçabilité',
  LOTS_COMPOSE: 'Mise en lots',
  PRODUCTION_MANAGE: 'Saisir la production',
  STOCK_VIEW: 'Consulter les stocks',
  STOCK_CHEMICALS_MANAGE: 'Gérer le stock chimique',
  SALES_VIEW: 'Consulter les ventes',
  SALES_MANAGE: 'Enregistrer une vente',
  ACCOUNTING_VIEW: 'Consulter la comptabilité',
  ACCOUNTING_MANAGE: 'Saisir les charges',
  USERS_MANAGE: 'Utilisateurs et rôles',
}

export interface User {
  id: string
  username: string
  fullName: string
  role: UserRole
  roleLabel: string
  permissions: Permission[]
  cin: string
  adresse: string
  telephone: string
  actif: boolean
}
export interface Role { id: UserRole; label: string; permissions: Permission[] }

export interface LotBalance { stage: ProductStage; productType: ProductType; quality: QualityGrade; pieces: number; kilograms: number; squareFeet: number }
export interface Lot {
  id: string; supplierName: string; hideKind: HideKind; status: LotStatus; receptionDate: string
  receivedWeightKg: number; receivedPieces: number; purchaseQuality: PurchaseQuality | null
  drumNumber: string | null; notes: string; balances: LotBalance[]
}
export interface ProductInventory {
  lotId: string; hideKind: HideKind; stage: ProductStage; productType: ProductType
  quality: QualityGrade; pieces: number; kilograms: number; squareFeet: number; vendable: boolean
}

export const CHEMICAL_STAGES = [
  'DESSALAGE_TREMPAGE', 'EPILAGE_PELANAGE', 'DECHAULAGE_CONFITAGE', 'DEGRAISSAGE', 'PICKLAGE', 'TANNAGE',
  'NEUTRALISATION', 'RETANNAGE', 'TEINTURE', 'NOURRITURE', 'FINISSAGE',
] as const
export type ChemicalStage = typeof CHEMICAL_STAGES[number]
export const CHEMICAL_STAGE_LABELS: Record<ChemicalStage, string> = {
  DESSALAGE_TREMPAGE: 'Dessalage & trempage', EPILAGE_PELANAGE: 'Épilage & pelanage', DECHAULAGE_CONFITAGE: 'Déchaulage & confitage',
  DEGRAISSAGE: 'Dégraissage', PICKLAGE: 'Picklage', TANNAGE: 'Tannage', NEUTRALISATION: 'Neutralisation',
  RETANNAGE: 'Retannage', TEINTURE: 'Teinture', NOURRITURE: 'Nourriture / graissage', FINISSAGE: 'Finissage de surface',
}
export interface Chemical {
  id: string; name: string; unit: string; stock: number; minStock: number
  lowStock: boolean; stage: ChemicalStage | 'AUTRE'; family: string; catalogItem: boolean
}
export interface CatalogEntry {
  id: string; name: string; unit: string; stage: ChemicalStage | 'AUTRE'; family: string; inStock: boolean
}

export interface RecentEvent { id: string; lotId: string; hideKind: HideKind; title: string; description: string; occurredAt: string }
export interface DashboardFinance {
  monthRevenue: number; monthPurchases: number; monthExpenses: number
  monthResult: number; yearRevenue: number; monthSalesCount: number
}
export interface Dashboard {
  activeLots: number; finishedLots: number; chemicalAlerts: number; completedTreatments: number
  lotsInRiviere: number; lotsInRoutanage: number
  wetBlueStockPieces: number; finishedStockSquareFeet: number
  recentEvents: RecentEvent[]
  /** `null` dès que le rôle ne porte pas DASHBOARD_FINANCE : le serveur ne calcule rien. */
  finance: DashboardFinance | null
}

export const NOTIFICATION_DESTINATIONS = ['PRODUCTION', 'CHEMICALS', 'TREATMENT_SHEET'] as const
export type NotificationDestination = typeof NOTIFICATION_DESTINATIONS[number]
export type NotificationSeverity = 'INFO' | 'WARNING'
export interface AppNotification {
  id: string; title: string; message: string; destination: NotificationDestination
  /** Fiche de production à ouvrir, quand la notification invite à saisir des résultats. */
  targetId: string | null
  occurredAt: string | null; severity: NotificationSeverity
  /** Lue par l'utilisateur courant : la marque est conservée par le serveur. */
  read: boolean
}

export interface ChemicalUsageInput { chemicalId: string; quantity: number }
export interface QualityOutputInput { quality: QualityGrade; pieces: number; kilograms: number; squareFeet: number }
export interface TreatmentHistory {
  stage: TreatmentStage; status: TreatmentStatus
  startedAt: string; expectedEndAt: string; completedAt: string | null
  operatorName: string; drumNumber: string | null; toolName: string | null
  inputPieces: number; outputPieces: number | null; wastePieces: number | null; waterVolumeLitres: number
  temperatureStartC?: number; temperatureEndC?: number; phStart?: number; phEnd?: number
  treatmentMinutes: number; inputKilograms: number; notes: string; chemicalUsages: ChemicalUsageHistory[]
}
export interface ChemicalUsageHistory { chemicalId: string; chemicalName: string; unit: string; quantity: number }
export interface LotEventHistory { eventType: string; title: string; description: string; occurredAt: string }
export interface LotHistory { treatments: TreatmentHistory[]; events: LotEventHistory[] }

export interface Sale {
  id: string; lotId: string; client: string; saleDate: string; stage: ProductStage
  quality: QualityGrade; unit: SaleUnit; quantity: number; unitPrice: number; totalAmount: number
}
export interface PurchaseLineInput { quality: PurchaseQuality; pieces: number; kilograms: number; unitPrice: number }
export interface PurchaseInput { supplier: string; kind: HideKind; lines: PurchaseLineInput[] }

export interface PurchaseLine {
  id: string; quality: PurchaseQuality; pieces: number; kilograms: number
  unitPrice: number; totalAmount: number
  /** Peaux déjà parties en lot, et reliquat encore disponible. */
  allocatedPieces: number; remainingPieces: number
}
export interface Purchase {
  id: string; supplier: string; kind: HideKind; date: string
  totalPieces: number; totalKilograms: number; totalAmount: number
  lines: PurchaseLine[]
}

/** Reliquat d'une ligne d'achat, unité sélectionnée lors de la mise en lots. */
export interface Reception {
  lineId: string; purchaseId: string; supplier: string; kind: HideKind
  quality: PurchaseQuality; date: string
  remainingPieces: number; remainingKilograms: number
}

export interface LotOrigin {
  purchaseId: string; supplier: string; quality: PurchaseQuality
  purchaseDate: string; pieces: number; kilograms: number
}
/** Composition d'un lot : réceptions d'origine et fournisseurs impliqués. */
export interface LotComposition {
  lotId: string; totalPieces: number; totalKilograms: number
  suppliers: string[]; origins: LotOrigin[]
}

export interface LotAllocationInput { lineId: string; pieces: number; kilograms: number }
export interface ComposeLotInput { allocations: LotAllocationInput[]; notes: string }

export const TREATMENT_STATUSES = ['EN_COURS', 'TERMINE'] as const
export type TreatmentStatus = typeof TREATMENT_STATUSES[number]
export const TREATMENT_STATUS_LABELS: Record<TreatmentStatus, string> = {
  EN_COURS: 'En cours', TERMINE: 'Terminé',
}

export interface TreatmentUsage { chemicalId: string; chemicalName: string; unit: string; quantity: number }

/** Fiche de production : entrées à l'ouverture, résultats à la fermeture. */
export interface TreatmentSheet {
  id: string; lotId: string; hideKind: HideKind
  stage: TreatmentStage; stageLabel: string
  status: TreatmentStatus; statusLabel: string
  startedAt: string; expectedEndAt: string; completedAt: string | null
  treatmentMinutes: number
  operatorName: string; drumNumber: string | null; toolName: string | null
  inputPieces: number; inputKilograms: number; waterVolumeLitres: number
  temperatureStartC: number | null; temperatureEndC: number | null
  phStart: number | null; phEnd: number | null
  outputPieces: number | null; wastePieces: number | null
  notes: string; chemicalFormula: string
  chemicalUsages: TreatmentUsage[]
}

export interface StartTreatmentInput {
  stage: TreatmentStage; startedAt: string; durationMinutes: number
  operatorName: string; drumNumber?: string; toolName?: string
  inputKilograms: number; inputPieces: number; waterVolumeLitres: number
  temperatureStartC?: number; phStart?: number; notes?: string
  chemicalUsages: ChemicalUsageInput[]
}

export interface RecordResultsInput {
  outputPieces: number; wastePieces: number
  temperatureEndC?: number; phEnd?: number
  completedAt?: string; notes?: string
  qualityOutputs: QualityOutputInput[]
}

export const EXPENSE_CATEGORIES = [
  'SALAIRES', 'ENERGIE', 'PRODUITS_CHIMIQUES', 'MAINTENANCE', 'TRANSPORT', 'LOYER', 'TAXES', 'AUTRE',
] as const
export type ExpenseCategory = typeof EXPENSE_CATEGORIES[number]
export const EXPENSE_CATEGORY_LABELS: Record<ExpenseCategory, string> = {
  SALAIRES: 'Salaires et charges sociales',
  ENERGIE: 'Énergie (électricité, gaz, eau)',
  PRODUITS_CHIMIQUES: 'Produits chimiques',
  MAINTENANCE: 'Maintenance et pièces',
  TRANSPORT: 'Transport et logistique',
  LOYER: 'Loyer et locaux',
  TAXES: 'Impôts et taxes',
  AUTRE: 'Autre charge',
}
export interface Expense {
  id: string; label: string; category: ExpenseCategory; categoryLabel: string
  amount: number; expenseDate: string; notes: string; createdBy: string
}
export interface ExpenseInput { label: string; category: ExpenseCategory; amount: number; expenseDate: string; notes: string }
export type LedgerEntryType = 'ACHAT' | 'VENTE' | 'CHARGE'
export interface LedgerEntry {
  date: string; type: LedgerEntryType; typeLabel: string; reference: string; label: string
  counterparty: string; debit: number; credit: number
}
export interface PartnerTotal { name: string; amount: number; operations: number }
export interface AccountingSummary {
  from: string; to: string
  revenue: number; purchases: number; expenses: number; grossMargin: number; netResult: number
  salesCount: number; purchaseCount: number; expenseCount: number
  expensesByCategory: Array<{ category: ExpenseCategory; label: string; amount: number }>
  monthly: Array<{ month: string; revenue: number; purchases: number; expenses: number; result: number }>
  topClients: PartnerTotal[]
  topSuppliers: PartnerTotal[]
}

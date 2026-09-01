# Domain vocabulary

The application uses one canonical representation for business vocabularies.

| Concept | Backend | PostgreSQL | React |
|---|---|---|---|
| HideKind | `HideKind` | `lots.hide_kind` | `HideKind` |
| QualityGrade | `QualityGrade` | `lot_quality_balances.quality`, `sales.quality` | `QualityGrade` |
| PurchaseQuality | `PurchaseQuality` | `lots.purchase_quality` | `PurchaseQuality` |
| ProductStage | `ProductStage` | `lot_quality_balances.stage`, `sales.stage` | `ProductStage` |
| ProductType | `ProductType` | `lot_quality_balances.product_type` | `ProductType` |
| LotStatus | `LotStatus` | `lots.status` | `LotStatus` |
| TreatmentStage | `TreatmentStage` | `treatment_records.stage` | `TreatmentStage` (alias of `ProductStage`) |
| SaleUnit | `SaleUnit` | `sales.unit` | `SaleUnit` |
| UserRole | `UserRole` | `roles.id` / `app_users.role_id` | `UserRole` |
| Permission | `Permission` | — (dérivée du rôle) | `Permission` |
| ExpenseCategory | `ExpenseCategory` | `expenses.category` | `ExpenseCategory` |

Java persistence uses `@Enumerated(EnumType.STRING)` for canonical enums. Migration `V5` normalizes legacy lower-case values and adds PostgreSQL checks. Role IDs are canonical enum names, while labels remain presentation concerns.

The React layer keeps the same canonical values in `types/domain.ts`; labels are centralized there instead of duplicated across screens.

`TreatmentStage` and `ProductStage` intentionally describe two different aggregates (operations vs. stock), but share the same ordered vocabulary. The mapping is explicit through `TreatmentStage.toProductStage()`.

package com.leatherfactoryerp.accounting;

import com.leatherfactoryerp.common.BusinessCalendar;
import com.leatherfactoryerp.purchases.Purchase;
import com.leatherfactoryerp.purchases.PurchaseRepository;
import com.leatherfactoryerp.sales.Sale;
import com.leatherfactoryerp.sales.SaleRepository;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Comptabilité d'exploitation de la tannerie. Le chiffre d'affaires vient des ventes,
 * le coût matière des achats de peaux, les charges de la saisie comptable.
 */
@Service
public class AccountingService {
    private static final int TOP_PARTNERS = 5;

    private final SaleRepository saleRepository;
    private final PurchaseRepository purchaseRepository;
    private final ExpenseRepository expenseRepository;

    public AccountingService(SaleRepository saleRepository, PurchaseRepository purchaseRepository, ExpenseRepository expenseRepository) {
        this.saleRepository = saleRepository;
        this.purchaseRepository = purchaseRepository;
        this.expenseRepository = expenseRepository;
    }

    @Transactional
    public AccountingSummaryResponse summary(LocalDate from, LocalDate to) {
        var period = Period.of(from, to);
        var sales = salesIn(period);
        var purchases = purchasesIn(period);
        var expenses = expensesIn(period);

        BigDecimal revenue = sum(sales, Sale::getTotalAmount);
        BigDecimal purchaseTotal = sum(purchases, Purchase::getTotalAmount);
        BigDecimal expenseTotal = sum(expenses, Expense::getAmount);

        return new AccountingSummaryResponse(
                period.from(), period.to(),
                revenue, purchaseTotal, expenseTotal,
                revenue.subtract(purchaseTotal),
                revenue.subtract(purchaseTotal).subtract(expenseTotal),
                sales.size(), purchases.size(), expenses.size(),
                expensesByCategory(expenses),
                monthlySeries(period, sales, purchases, expenses),
                topPartners(sales, s -> s.getClient() == null ? "Client non renseigné" : s.getClient().getName(), Sale::getTotalAmount),
                topPartners(purchases, Purchase::getSupplierName, Purchase::getTotalAmount)
        );
    }

    @Transactional
    public List<LedgerEntryResponse> ledger(LocalDate from, LocalDate to) {
        var period = Period.of(from, to);
        var entries = new ArrayList<LedgerEntryResponse>();

        salesIn(period).forEach(sale -> entries.add(LedgerEntryResponse.sale(
                BusinessCalendar.toLocalDate(sale.getSaleDate()),
                sale.getId(),
                sale.getLot().getId() + " · " + sale.getStage().name() + " · qualité " + sale.getQuality().name(),
                sale.getClient() == null ? "Client non renseigné" : sale.getClient().getName(),
                sale.getTotalAmount())));

        purchasesIn(period).forEach(purchase -> entries.add(LedgerEntryResponse.purchase(
                purchase.getPurchaseDate(),
                purchase.getId(),
                "Réception " + purchase.getHideKind().name().toLowerCase() + " - "
                        + purchase.totalPieces() + " peaux"
                        + (purchase.getHideKind().isBovin() ? ", " + purchase.totalKilograms() + " kg" : "")
                        + " en " + purchase.getLines().size() + " qualité(s)",
                purchase.getSupplierName(),
                purchase.getTotalAmount())));

        expensesIn(period).forEach(expense -> entries.add(LedgerEntryResponse.expense(
                expense.getExpenseDate(),
                "CHG-" + expense.getId().toString().substring(0, 8).toUpperCase(),
                expense.getLabel(),
                expense.getCategory().getLabel(),
                expense.getAmount())));

        entries.sort(Comparator.comparing(LedgerEntryResponse::date).reversed()
                .thenComparing(LedgerEntryResponse::reference));
        return entries;
    }

    @Transactional
    public List<ExpenseResponse> findExpenses(LocalDate from, LocalDate to) {
        var period = Period.of(from, to);
        return expensesIn(period).stream().map(ExpenseResponse::from).toList();
    }

    @Transactional
    public ExpenseResponse createExpense(CreateExpenseRequest request, String createdBy) {
        if (request.expenseDate().isAfter(BusinessCalendar.today())) {
            throw new IllegalArgumentException("La date d'une charge ne peut pas être dans le futur.");
        }
        var expense = new Expense(
                request.label().trim(),
                request.category(),
                request.amount(),
                request.expenseDate(),
                request.notes() == null ? "" : request.notes().trim(),
                createdBy
        );
        expenseRepository.save(expense);
        return ExpenseResponse.from(expense);
    }

    @Transactional
    public void deleteExpense(UUID id) {
        if (!expenseRepository.existsById(id)) {
            throw new IllegalArgumentException("Charge introuvable.");
        }
        expenseRepository.deleteById(id);
    }

    private List<Sale> salesIn(Period period) {
        return saleRepository.findAllBySaleDateBetweenOrderBySaleDateDesc(
                BusinessCalendar.startOfDay(period.from()), BusinessCalendar.endOfDay(period.to()));
    }

    private List<Purchase> purchasesIn(Period period) {
        return purchaseRepository.findAllByPurchaseDateBetweenOrderByPurchaseDateDesc(period.from(), period.to());
    }

    private List<Expense> expensesIn(Period period) {
        return expenseRepository.findAllByExpenseDateBetweenOrderByExpenseDateDesc(period.from(), period.to());
    }

    private static List<AccountingSummaryResponse.CategoryTotal> expensesByCategory(List<Expense> expenses) {
        var totals = new LinkedHashMap<ExpenseCategory, BigDecimal>();
        expenses.forEach(e -> totals.merge(e.getCategory(), e.getAmount(), BigDecimal::add));
        return totals.entrySet().stream()
                .sorted(Map.Entry.<ExpenseCategory, BigDecimal>comparingByValue().reversed())
                .map(e -> new AccountingSummaryResponse.CategoryTotal(e.getKey(), e.getKey().getLabel(), e.getValue()))
                .toList();
    }

    private static List<AccountingSummaryResponse.MonthlyPoint> monthlySeries(
            Period period, List<Sale> sales, List<Purchase> purchases, List<Expense> expenses) {
        var revenue = new LinkedHashMap<YearMonth, BigDecimal>();
        var purchased = new LinkedHashMap<YearMonth, BigDecimal>();
        var charged = new LinkedHashMap<YearMonth, BigDecimal>();

        for (var month = YearMonth.from(period.from()); !month.isAfter(YearMonth.from(period.to())); month = month.plusMonths(1)) {
            revenue.put(month, BigDecimal.ZERO);
            purchased.put(month, BigDecimal.ZERO);
            charged.put(month, BigDecimal.ZERO);
        }
        sales.forEach(s -> revenue.merge(YearMonth.from(BusinessCalendar.toLocalDate(s.getSaleDate())), s.getTotalAmount(), BigDecimal::add));
        purchases.forEach(p -> purchased.merge(YearMonth.from(p.getPurchaseDate()), p.getTotalAmount(), BigDecimal::add));
        expenses.forEach(e -> charged.merge(YearMonth.from(e.getExpenseDate()), e.getAmount(), BigDecimal::add));

        return revenue.keySet().stream().sorted().map(month -> {
            BigDecimal in = revenue.getOrDefault(month, BigDecimal.ZERO);
            BigDecimal out = purchased.getOrDefault(month, BigDecimal.ZERO);
            BigDecimal charges = charged.getOrDefault(month, BigDecimal.ZERO);
            return new AccountingSummaryResponse.MonthlyPoint(month.toString(), in, out, charges, in.subtract(out).subtract(charges));
        }).toList();
    }

    private static <T> List<AccountingSummaryResponse.PartnerTotal> topPartners(
            List<T> items, java.util.function.Function<T, String> name, java.util.function.Function<T, BigDecimal> amount) {
        var totals = new LinkedHashMap<String, BigDecimal>();
        var counts = new LinkedHashMap<String, Long>();
        items.forEach(item -> {
            String key = name.apply(item);
            totals.merge(key, amount.apply(item), BigDecimal::add);
            counts.merge(key, 1L, Long::sum);
        });
        return totals.entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
                .limit(TOP_PARTNERS)
                .map(e -> new AccountingSummaryResponse.PartnerTotal(e.getKey(), e.getValue(), counts.get(e.getKey())))
                .toList();
    }

    private static <T> BigDecimal sum(List<T> items, java.util.function.Function<T, BigDecimal> amount) {
        return items.stream().map(amount).filter(java.util.Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Période demandée, bornée à un intervalle cohérent. Par défaut : l'année civile en cours. */
    private record Period(LocalDate from, LocalDate to) {
        static Period of(LocalDate from, LocalDate to) {
            LocalDate today = BusinessCalendar.today();
            LocalDate end = to == null ? today : to;
            LocalDate start = from == null ? end.withDayOfYear(1) : from;
            if (start.isAfter(end)) {
                throw new IllegalArgumentException("La date de début doit précéder la date de fin.");
            }
            return new Period(start, end);
        }
    }
}

package com.leatherfactoryerp.accounting;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record AccountingSummaryResponse(
        LocalDate from,
        LocalDate to,
        BigDecimal revenue,
        BigDecimal purchases,
        BigDecimal expenses,
        BigDecimal grossMargin,
        BigDecimal netResult,
        long salesCount,
        long purchaseCount,
        long expenseCount,
        List<CategoryTotal> expensesByCategory,
        List<MonthlyPoint> monthly,
        List<PartnerTotal> topClients,
        List<PartnerTotal> topSuppliers
) {
    public record CategoryTotal(ExpenseCategory category, String label, BigDecimal amount) {}

    public record MonthlyPoint(String month, BigDecimal revenue, BigDecimal purchases, BigDecimal expenses, BigDecimal result) {}

    public record PartnerTotal(String name, BigDecimal amount, long operations) {}
}

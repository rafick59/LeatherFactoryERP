package com.leatherfactoryerp.dashboard;

import java.math.BigDecimal;
import java.util.List;

/**
 * Le bloc {@code finance} est {@code null} pour tout rôle dépourvu de
 * {@code DASHBOARD_FINANCE} : les chiffres ne sont pas seulement masqués côté React,
 * ils ne sont jamais calculés ni transmis.
 */
public record DashboardResponse(
        long activeLots,
        long finishedLots,
        long chemicalAlerts,
        long completedTreatments,
        long lotsInRiviere,
        long lotsInRoutanage,
        BigDecimal wetBlueStockPieces,
        BigDecimal finishedStockSquareFeet,
        List<RecentEventResponse> recentEvents,
        FinanceSummary finance
) {
    public record FinanceSummary(
            BigDecimal monthRevenue,
            BigDecimal monthPurchases,
            BigDecimal monthExpenses,
            BigDecimal monthResult,
            BigDecimal yearRevenue,
            long monthSalesCount
    ) {}
}

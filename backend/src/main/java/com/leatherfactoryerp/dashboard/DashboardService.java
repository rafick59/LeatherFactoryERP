package com.leatherfactoryerp.dashboard;

import com.leatherfactoryerp.accounting.AccountingService;
import com.leatherfactoryerp.chemicals.ChemicalProductRepository;
import com.leatherfactoryerp.common.BusinessCalendar;
import com.leatherfactoryerp.lots.LotEventRepository;
import com.leatherfactoryerp.lots.LotQualityBalanceRepository;
import com.leatherfactoryerp.lots.LotRepository;
import com.leatherfactoryerp.lots.LotStatus;
import com.leatherfactoryerp.lots.ProductStage;
import com.leatherfactoryerp.lots.TreatmentRecordRepository;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.stereotype.Service;

@Service
public class DashboardService {
    private final LotRepository lotRepository;
    private final LotQualityBalanceRepository balanceRepository;
    private final ChemicalProductRepository chemicalProductRepository;
    private final TreatmentRecordRepository treatmentRecordRepository;
    private final LotEventRepository lotEventRepository;
    private final AccountingService accountingService;

    public DashboardService(
            LotRepository lotRepository,
            LotQualityBalanceRepository balanceRepository,
            ChemicalProductRepository chemicalProductRepository,
            TreatmentRecordRepository treatmentRecordRepository,
            LotEventRepository lotEventRepository,
            AccountingService accountingService
    ) {
        this.lotRepository = lotRepository;
        this.balanceRepository = balanceRepository;
        this.chemicalProductRepository = chemicalProductRepository;
        this.treatmentRecordRepository = treatmentRecordRepository;
        this.lotEventRepository = lotEventRepository;
        this.accountingService = accountingService;
    }

    @Transactional
    public DashboardResponse getDashboard(boolean includeFinance) {
        var lots = lotRepository.findAll();
        var balances = balanceRepository.findAll().stream().filter(balance -> !balance.empty()).toList();

        BigDecimal wetBluePieces = balances.stream()
                .filter(balance -> balance.getStage() == ProductStage.RIVIERE)
                .map(balance -> BigDecimal.valueOf(balance.getPieces()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal finishedSquareFeet = balances.stream()
                .filter(balance -> balance.getStage() == ProductStage.FINITION)
                .map(balance -> balance.getSquareFeet())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new DashboardResponse(
                lots.stream().filter(lot -> lot.getStatus() != LotStatus.FINI && lot.getStatus() != LotStatus.VENDU).count(),
                lots.stream().filter(lot -> lot.getStatus() == LotStatus.FINI).count(),
                chemicalProductRepository.findLowStock().size(),
                treatmentRecordRepository.count(),
                lots.stream().filter(lot -> lot.getStatus() == LotStatus.RIVIERE).count(),
                lots.stream().filter(lot -> lot.getStatus() == LotStatus.ROUTANAGE).count(),
                wetBluePieces,
                finishedSquareFeet,
                lotEventRepository.findTop8ByOrderByOccurredAtDesc().stream().map(RecentEventResponse::from).toList(),
                includeFinance ? finance() : null
        );
    }

    private DashboardResponse.FinanceSummary finance() {
        LocalDate today = BusinessCalendar.today();
        var month = accountingService.summary(today.withDayOfMonth(1), today);
        var year = accountingService.summary(today.withDayOfYear(1), today);
        return new DashboardResponse.FinanceSummary(
                month.revenue(),
                month.purchases(),
                month.expenses(),
                month.netResult(),
                year.revenue(),
                month.salesCount()
        );
    }
}

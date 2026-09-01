package com.leatherfactoryerp.lots;

import com.leatherfactoryerp.chemicals.ChemicalProductRepository;
import com.leatherfactoryerp.chemicals.ChemicalStockMovement;
import com.leatherfactoryerp.chemicals.ChemicalStockMovementRepository;
import com.leatherfactoryerp.chemicals.ChemicalUsage;
import jakarta.transaction.Transactional;
import java.util.List;
import java.math.BigDecimal;
import org.springframework.stereotype.Service;

@Service
public class LotService {
    private final LotRepository lotRepository;
    private final LotEventRepository lotEventRepository;
    private final TreatmentRecordRepository treatmentRecordRepository;
    private final ChemicalProductRepository chemicalProductRepository;
    private final ChemicalStockMovementRepository stockMovementRepository;
    private final LotQualityBalanceRepository balanceRepository;

    public LotService(
            LotRepository lotRepository,
            LotEventRepository lotEventRepository,
            TreatmentRecordRepository treatmentRecordRepository,
            ChemicalProductRepository chemicalProductRepository,
            ChemicalStockMovementRepository stockMovementRepository,
            LotQualityBalanceRepository balanceRepository
    ) {
        this.lotRepository = lotRepository;
        this.lotEventRepository = lotEventRepository;
        this.treatmentRecordRepository = treatmentRecordRepository;
        this.chemicalProductRepository = chemicalProductRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.balanceRepository = balanceRepository;
    }

    @Transactional
    public LotResponse completeTreatment(String lotId, CompleteTreatmentRequest request) {
        var lot = lotRepository.findById(lotId)
                .orElseThrow(() -> new IllegalArgumentException("Lot introuvable."));
        validateTreatment(lot, request);

        var treatment = new TreatmentRecord(
                lot,
                request.stage(),
                request.startedAt(),
                request.startedAt().plusMinutes(request.durationMinutes()),
                request.operatorName().trim(),
                request.drumNumber().trim(),
                request.inputPieces(),
                request.outputPieces(),
                request.wastePieces(),
                request.waterVolumeLitres(),
                request.temperatureStartC(),
                request.temperatureEndC(),
                request.phStart(),
                request.phEnd(),
                request.inputKilograms(),
                blankToEmpty(request.notes())
        );

        var formulaParts = new java.util.ArrayList<String>();
        for (var usage : safeUsages(request.chemicalUsages())) {
            var chemical = chemicalProductRepository.findById(usage.chemicalId())
                    .orElseThrow(() -> new IllegalArgumentException("Produit chimique introuvable : " + usage.chemicalId()));
            chemical.issue(usage.quantity());
            treatment.addChemicalUsage(new ChemicalUsage(treatment, chemical, usage.quantity()));
            formulaParts.add(chemical.getName() + "*" + usage.quantity().stripTrailingZeros().toPlainString() + " " + chemical.getUnit());
            stockMovementRepository.save(new ChemicalStockMovement(
                    chemical,
                    usage.quantity().negate(),
                    "Consommation - " + request.stage().name() + " / " + lot.getId()
            ));
        }
        treatment.setChemicalFormula(String.join(" + ", formulaParts));

        treatmentRecordRepository.save(treatment);
        if (request.stage() == TreatmentStage.RIVIERE) {
            createWetBlueBalances(lot, request);
        } else {
            moveCurrentBalances(lot, request.stage());
        }
        lot.advanceTo(request.stage().resultingLotStatus(), request.drumNumber().trim());
        String qualitySummary = request.stage() == TreatmentStage.RIVIERE
                ? ", Wet Blue classé " + request.qualityOutputs().stream().filter(q -> q.pieces() > 0).map(q -> q.quality().name()).sorted().collect(java.util.stream.Collectors.joining(", "))
                : "";
        lotEventRepository.save(new LotEvent(
                lot,
                LotEventType.TREATMENT_COMPLETED,
                request.stage().label() + " terminée",
                "Lot " + lot.getId() + " : " + request.outputPieces() + "/" + request.inputPieces()
                        + " peaux en sortie, " + request.wastePieces() + " pertes" + qualitySummary + "."
        ));
        return LotResponse.from(lot);
    }

    @Transactional
    public List<LotResponse> findLots() {
        return lotRepository.findAllByOrderByCreatedAtDesc().stream().map(LotResponse::from).toList();
    }


    @Transactional
    public LotHistoryResponse findHistory(String lotId) {
        if (!lotRepository.existsById(lotId)) {
            throw new IllegalArgumentException("Lot introuvable.");
        }
        var treatments = treatmentRecordRepository.findAllByLot_IdOrderByStartedAtAsc(lotId).stream()
                .map(t -> new LotHistoryResponse.TreatmentHistory(
                        t.getStage().name(), t.getStartedAt(), t.getCompletedAt(), t.getOperatorName(),
                        t.getDrumNumber(), t.getInputPieces(), t.getOutputPieces(), t.getWastePieces(),
                        t.getWaterVolumeLitres(), t.getTemperatureStartC(), t.getTemperatureEndC(),
                        t.getPhStart(), t.getPhEnd(), t.getTreatmentMinutes(),
                        t.getInputKilograms(), t.getNotes(),
                        t.getChemicalUsages().stream().map(u -> new LotHistoryResponse.ChemicalUsageHistory(
                                u.getChemical().getId(), u.getChemical().getName(), u.getChemical().getUnit(), u.getQuantity()
                        )).toList()
                )).toList();
        var events = lotEventRepository.findAllByLot_IdOrderByOccurredAtAsc(lotId).stream()
                .map(e -> new LotHistoryResponse.EventHistory(
                        e.getEventType().name(), e.getTitle(), e.getDescription(), e.getOccurredAt()
                )).toList();
        return new LotHistoryResponse(treatments, events);
    }

    private void validateTreatment(Lot lot, CompleteTreatmentRequest request) {
        if (!lot.getStatus().equals(request.stage().requiredLotStatus())) {
            throw new IllegalArgumentException(
                    "L'étape " + request.stage().label() + " n'est pas disponible pour ce lot. Ordre obligatoire : 1. Rivière, 2. Routanage, 3. Finition."
            );
        }
        if (treatmentRecordRepository.existsByLot_IdAndStage(lot.getId(), request.stage())) {
            throw new IllegalArgumentException("Cette étape est déjà enregistrée pour ce lot.");
        }
        if (request.stage() == TreatmentStage.ROUTANAGE
                && !treatmentRecordRepository.existsByLot_IdAndStage(lot.getId(), TreatmentStage.RIVIERE)) {
            throw new IllegalArgumentException("Le routanage ne peut être saisi qu'après la Rivière.");
        }
        if (request.stage() == TreatmentStage.FINITION
                && !treatmentRecordRepository.existsByLot_IdAndStage(lot.getId(), TreatmentStage.ROUTANAGE)) {
            throw new IllegalArgumentException("La finition ne peut être saisie qu'après le Routanage.");
        }
      
        if (request.outputPieces() + request.wastePieces() != request.inputPieces()) {
            throw new IllegalArgumentException("Sortie et pertes doivent correspondre exactement à la quantité entrante.");
        }
        // Le lot doit être pesé en kg pour chaque traitement.
        if (request.inputKilograms() == null || request.inputKilograms().signum() <= 0) {
            throw new IllegalArgumentException("Le poids du lot en kg est obligatoire pour chaque traitement.");
        }
    }

    private void createWetBlueBalances(Lot lot, CompleteTreatmentRequest request) {
        var outputs = request.qualityOutputs() == null ? List.<QualityOutputRequest>of() : request.qualityOutputs();
        if (outputs.isEmpty()) throw new IllegalArgumentException("La qualité du Wet Blue doit être renseignée à la sortie de Rivière.");
        int pieces = outputs.stream().mapToInt(QualityOutputRequest::pieces).sum();
        if (pieces != request.outputPieces()) throw new IllegalArgumentException("La répartition des qualités doit correspondre au nombre de peaux en sortie.");
        for (var output : outputs) {
            if (output.pieces() == 0 && (output.kilograms() == null || output.kilograms().signum() == 0)) continue;
            var balance = new LotQualityBalance(lot, ProductStage.RIVIERE, ProductType.WET_BLUE, output.quality(),
                    output.pieces(), nz(output.kilograms()), nz(output.squareFeet()));
            lot.addBalance(balance);
            balanceRepository.save(balance);
        }
    }

    private static String blankToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    private static List<ChemicalUsageRequest> safeUsages(List<ChemicalUsageRequest> usages) {
        return usages == null ? List.of() : usages;
    }

    private static BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private void moveCurrentBalances(Lot lot, TreatmentStage stage) {
        ProductStage from = stage.previousProductStage();
        ProductStage to = stage.toProductStage();
        ProductType type = stage.toProductType();
        var balances = balanceRepository.findAllByLot_IdAndStage(lot.getId(), from);
        if (balances.isEmpty()) throw new IllegalArgumentException("Aucun stock disponible à l'étape précédente.");
        balances.forEach(b -> b.moveTo(to, type));
        balanceRepository.saveAll(balances);
    }

}

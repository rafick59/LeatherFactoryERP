package com.leatherfactoryerp.lots;

import com.leatherfactoryerp.chemicals.ChemicalProductRepository;
import com.leatherfactoryerp.chemicals.ChemicalStockMovement;
import com.leatherfactoryerp.chemicals.ChemicalStockMovementRepository;
import com.leatherfactoryerp.chemicals.ChemicalUsage;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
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

    /**
     * Premier temps : ouvre la fiche de production avec les paramètres d'entrée.
     * Les produits chimiques sont déduits du stock dès maintenant, puisqu'ils sont versés au foulon.
     * Le lot ne change pas encore d'étape : il ne l'aura franchie qu'à la saisie des résultats.
     */
    @Transactional
    public TreatmentSheetResponse startTreatment(String lotId, StartTreatmentRequest request) {
        var lot = lotRepository.findById(lotId)
                .orElseThrow(() -> new IllegalArgumentException("Lot introuvable."));
        validateStage(lot, request.stage());
        if (request.inputKilograms() == null || request.inputKilograms().signum() <= 0) {
            throw new IllegalArgumentException("Le poids du lot en kg est obligatoire pour chaque traitement.");
        }
        String drumNumber = blankToNull(request.drumNumber());
        String toolName = blankToNull(request.toolName());
        if (request.stage().usesDrum() && drumNumber == null) {
            throw new IllegalArgumentException("Le foulon est obligatoire pour l'\u00e9tape " + request.stage().label() + ".");
        }
        if (!request.stage().usesDrum() && toolName == null) {
            throw new IllegalArgumentException("L'outil de finition est obligatoire.");
        }

        var treatment = new TreatmentRecord(
                lot,
                request.stage(),
                request.startedAt(),
                request.durationMinutes(),
                request.operatorName().trim(),
                drumNumber,
                toolName,
                request.inputPieces(),
                request.waterVolumeLitres(),
                request.temperatureStartC(),
                request.phStart(),
                request.inputKilograms(),
                blankToEmpty(request.notes())
        );

        var formulaParts = new ArrayList<String>();
        for (var usage : safeUsages(request.chemicalUsages())) {
            var chemical = chemicalProductRepository.findById(usage.chemicalId())
                    .orElseThrow(() -> new IllegalArgumentException("Produit chimique introuvable : " + usage.chemicalId()));
            chemical.issue(usage.quantity());
            treatment.addChemicalUsage(new ChemicalUsage(treatment, chemical, usage.quantity()));
            formulaParts.add(chemical.getName() + "*" + usage.quantity().stripTrailingZeros().toPlainString() + " " + chemical.getUnit());
            stockMovementRepository.save(new ChemicalStockMovement(
                    chemical, usage.quantity().negate(),
                    "Consommation - " + request.stage().name() + " / " + lot.getId()));
        }
        treatment.setChemicalFormula(String.join(" + ", formulaParts));
        treatmentRecordRepository.save(treatment);

        if (drumNumber != null) lot.setDrumNumber(drumNumber);
        String poste = drumNumber != null ? "foulon " + drumNumber : "outil " + toolName;
        lotEventRepository.save(new LotEvent(
                lot, LotEventType.TREATMENT_STARTED, request.stage().label() + " lancée",
                "Lot " + lot.getId() + " : " + request.inputPieces() + " peaux, " + poste
                        + ", fin prévue " + treatment.getExpectedEndAt() + "."));

        return TreatmentSheetResponse.from(treatment);
    }

    /**
     * Second temps : enregistre les résultats du foulon, fait avancer le lot et,
     * à la sortie de Rivière, crée les soldes de Wet Blue par qualité.
     */
    @Transactional
    public TreatmentSheetResponse recordResults(UUID treatmentId, RecordResultsRequest request) {
        var treatment = treatmentRecordRepository.findById(treatmentId)
                .orElseThrow(() -> new IllegalArgumentException("Fiche de production introuvable."));
        var lot = treatment.getLot();

        treatment.recordResults(
                request.outputPieces(),
                request.wastePieces(),
                request.temperatureEndC(),
                request.phEnd(),
                request.completedAt(),
                request.notes());

        if (treatment.getStage() == TreatmentStage.RIVIERE) {
            createWetBlueBalances(lot, request, treatment.getOutputPieces());
        } else {
            moveCurrentBalances(lot, treatment.getStage(), request);
        }
        lot.advanceTo(treatment.getStage().resultingLotStatus(), treatment.getDrumNumber());

        String qualitySummary = treatment.getStage() == TreatmentStage.RIVIERE
                ? ", Wet Blue classé " + safeOutputs(request.qualityOutputs()).stream()
                    .filter(output -> output.pieces() > 0)
                    .map(output -> output.quality().name()).sorted().collect(Collectors.joining(", "))
                : "";
        lotEventRepository.save(new LotEvent(
                lot, LotEventType.TREATMENT_COMPLETED, treatment.getStage().label() + " terminée",
                "Lot " + lot.getId() + " : " + request.outputPieces() + "/" + treatment.getInputPieces()
                        + " peaux en sortie, " + request.wastePieces() + " pertes" + qualitySummary + "."));

        return TreatmentSheetResponse.from(treatment);
    }

    @Transactional
    public TreatmentSheetResponse findSheet(UUID treatmentId) {
        return TreatmentSheetResponse.from(treatmentRecordRepository.findById(treatmentId)
                .orElseThrow(() -> new IllegalArgumentException("Fiche de production introuvable.")));
    }

    /** Fiches encore ouvertes, la plus ancienne d'abord. */
    @Transactional
    public List<TreatmentSheetResponse> findPendingSheets() {
        return treatmentRecordRepository.findAllByStatusOrderByExpectedEndAtAsc(TreatmentStatus.EN_COURS)
                .stream().map(TreatmentSheetResponse::from).toList();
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
                        t.getStage().name(), t.getStatus().name(), t.getStartedAt(), t.getExpectedEndAt(),
                        t.getCompletedAt(), t.getOperatorName(),
                        t.getDrumNumber(), t.getToolName(), t.getInputPieces(), t.getOutputPieces(), t.getWastePieces(),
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

    /**
     * Règle du flux : la sortie d'une étape est l'entrée de la suivante, dans l'ordre
     * Rivière -> Routanage -> Finition. Seule la Finition se répète.
     */
    private void validateStage(Lot lot, TreatmentStage stage) {
        if (!stage.allowedLotStatuses().contains(lot.getStatus())) {
            throw new IllegalArgumentException(
                    "L'étape " + stage.label() + " n'est pas disponible pour ce lot. "
                            + "Ordre obligatoire : 1. Rivière, 2. Routanage, 3. Finition.");
        }
        if (!stage.repeatable() && treatmentRecordRepository.existsByLot_IdAndStage(lot.getId(), stage)) {
            throw new IllegalArgumentException("Cette étape est déjà ouverte ou enregistrée pour ce lot.");
        }
        // Une seule fiche à la fois par lot : le poste en cours doit rendre ses résultats.
        if (treatmentRecordRepository.existsByLot_IdAndStatus(lot.getId(), TreatmentStatus.EN_COURS)) {
            throw new IllegalArgumentException(
                    "Un traitement est déjà en cours pour ce lot : saisissez d'abord ses résultats.");
        }
        if (stage == TreatmentStage.ROUTANAGE
                && !treatmentRecordRepository.existsByLot_IdAndStage(lot.getId(), TreatmentStage.RIVIERE)) {
            throw new IllegalArgumentException("Le routanage ne peut être saisi qu'après la Rivière.");
        }
        if (stage == TreatmentStage.FINITION
                && !treatmentRecordRepository.existsByLot_IdAndStage(lot.getId(), TreatmentStage.ROUTANAGE)) {
            throw new IllegalArgumentException("La finition ne peut être saisie qu'après le Routanage.");
        }
    }

    private void createWetBlueBalances(Lot lot, RecordResultsRequest request, int outputPieces) {
        var outputs = safeOutputs(request.qualityOutputs());
        if (outputs.isEmpty()) {
            throw new IllegalArgumentException("La qualité du Wet Blue doit être renseignée à la sortie de Rivière.");
        }
        int pieces = outputs.stream().mapToInt(QualityOutputRequest::pieces).sum();
        if (pieces != outputPieces) {
            throw new IllegalArgumentException("La répartition des qualités doit correspondre au nombre de peaux en sortie.");
        }
        for (var output : outputs) {
            boolean empty = output.pieces() == 0
                    && nz(output.kilograms()).signum() == 0
                    && nz(output.squareFeet()).signum() == 0;
            if (empty) continue;
            // Le Wet Blue est mesuré au pied carré dès la sortie de Rivière : c'est la surface
            // qui suit le produit jusqu'à la vente.
            if (nz(output.squareFeet()).signum() <= 0) {
                throw new IllegalArgumentException(
                        "La surface en pi² est obligatoire à la sortie de Rivière (qualité " + output.quality().name() + ").");
            }
            var balance = new LotQualityBalance(lot, ProductStage.RIVIERE, ProductType.WET_BLUE, output.quality(),
                    output.pieces(), nz(output.kilograms()), nz(output.squareFeet()));
            lot.addBalance(balance);
            balanceRepository.save(balance);
        }
    }

    /**
     * Fait passer le stock à l'étape suivante. La surface d'entrée est celle de l'étape
     * précédente ; la surface de sortie est saisie par l'atelier, qualité par qualité,
     * car le travail humide la fait varier.
     */
    private void moveCurrentBalances(Lot lot, TreatmentStage stage, RecordResultsRequest request) {
        ProductStage to = stage.toProductStage();
        ProductType type = stage.toProductType();
        var balances = balanceRepository.findAllByLot_IdAndStage(lot.getId(), stage.previousProductStage());
        if (balances.isEmpty()) {
            // Finition supplémentaire : le cuir est déjà fini, on le retravaille sur place.
            balances = balanceRepository.findAllByLot_IdAndStage(lot.getId(), to);
        }
        if (balances.isEmpty()) throw new IllegalArgumentException("Aucun stock disponible à l'étape précédente.");

        var outputs = safeOutputs(request.qualityOutputs());
        if (outputs.isEmpty()) {
            throw new IllegalArgumentException(
                    "La surface de sortie doit être renseignée pour chaque qualité à l'étape " + stage.label() + ".");
        }
        for (var balance : balances) {
            var output = outputs.stream()
                    .filter(candidate -> candidate.quality() == balance.getQuality())
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException(
                            "La surface de sortie est manquante pour la qualité " + balance.getQuality().name() + "."));
            balance.updateSquareFeet(output.squareFeet());
            balance.moveTo(to, type);
        }
        balanceRepository.saveAll(balances);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static String blankToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    private static List<ChemicalUsageRequest> safeUsages(List<ChemicalUsageRequest> usages) {
        return usages == null ? List.of() : usages;
    }

    private static List<QualityOutputRequest> safeOutputs(List<QualityOutputRequest> outputs) {
        return outputs == null ? List.of() : outputs;
    }

    private static BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}

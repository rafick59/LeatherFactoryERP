package com.leatherfactoryerp.accounting;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Écriture du journal comptable. Le journal est dérivé des opérations réelles :
 * un achat de peaux, une vente de cuir ou une charge d'exploitation.
 */
public record LedgerEntryResponse(
        LocalDate date,
        LedgerEntryType type,
        String typeLabel,
        String reference,
        String label,
        String counterparty,
        BigDecimal debit,
        BigDecimal credit
) {
    public enum LedgerEntryType {
        ACHAT("Achat de peaux"),
        VENTE("Vente de cuir"),
        CHARGE("Charge d'exploitation");

        private final String label;
        LedgerEntryType(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    public static LedgerEntryResponse purchase(LocalDate date, String reference, String label, String supplier, BigDecimal amount) {
        return new LedgerEntryResponse(date, LedgerEntryType.ACHAT, LedgerEntryType.ACHAT.getLabel(),
                reference, label, supplier, amount, BigDecimal.ZERO);
    }

    public static LedgerEntryResponse sale(LocalDate date, String reference, String label, String client, BigDecimal amount) {
        return new LedgerEntryResponse(date, LedgerEntryType.VENTE, LedgerEntryType.VENTE.getLabel(),
                reference, label, client, BigDecimal.ZERO, amount);
    }

    public static LedgerEntryResponse expense(LocalDate date, String reference, String label, String category, BigDecimal amount) {
        return new LedgerEntryResponse(date, LedgerEntryType.CHARGE, LedgerEntryType.CHARGE.getLabel(),
                reference, label, category, amount, BigDecimal.ZERO);
    }
}

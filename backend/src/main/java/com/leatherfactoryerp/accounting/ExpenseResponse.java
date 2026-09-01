package com.leatherfactoryerp.accounting;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ExpenseResponse(
        String id,
        String label,
        ExpenseCategory category,
        String categoryLabel,
        BigDecimal amount,
        LocalDate expenseDate,
        String notes,
        String createdBy
) {
    public static ExpenseResponse from(Expense expense) {
        return new ExpenseResponse(
                expense.getId().toString(),
                expense.getLabel(),
                expense.getCategory(),
                expense.getCategory().getLabel(),
                expense.getAmount(),
                expense.getExpenseDate(),
                expense.getNotes(),
                expense.getCreatedBy()
        );
    }
}

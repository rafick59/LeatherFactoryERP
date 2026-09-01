package com.leatherfactoryerp.accounting;

import java.util.Arrays;
import java.util.List;

public record ExpenseCategoryResponse(ExpenseCategory id, String label) {
    public static List<ExpenseCategoryResponse> all() {
        return Arrays.stream(ExpenseCategory.values())
                .map(category -> new ExpenseCategoryResponse(category, category.getLabel()))
                .toList();
    }
}

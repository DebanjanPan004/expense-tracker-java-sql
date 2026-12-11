package com.expensetracker.model;

import java.math.BigDecimal;

/**
 * Evaluates a budget against actual spending and reports status.
 */
public class BudgetAlert {
    public enum Status {
        OK,
        WARNING,
        EXCEEDED
    }

    private final Budget budget;
    private final BigDecimal spentAmount;
    private final double usagePercentage;
    private final Status status;

    public BudgetAlert(Budget budget, BigDecimal spentAmount, double usagePercentage, Status status) {
        this.budget = budget;
        this.spentAmount = spentAmount;
        this.usagePercentage = usagePercentage;
        this.status = status;
    }

    public Budget getBudget() {
        return budget;
    }

    public BigDecimal getSpentAmount() {
        return spentAmount;
    }

    public double getUsagePercentage() {
        return usagePercentage;
    }

    public Status getStatus() {
        return status;
    }

    public String getScopeLabel() {
        return budget.isOverallBudget() ? "OVERALL" : budget.getCategoryName();
    }
}

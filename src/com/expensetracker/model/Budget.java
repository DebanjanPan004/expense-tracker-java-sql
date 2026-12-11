package com.expensetracker.model;

import java.math.BigDecimal;
import java.time.YearMonth;

/**
 * Represents a monthly budget limit, either overall (categoryId == null) or per category.
 */
public class Budget {
    private int id;
    private Integer categoryId; // null represents overall monthly budget
    private String categoryName;
    private YearMonth monthYear;
    private BigDecimal limitAmount;
    private int alertThresholdPct;

    public Budget() {}

    public Budget(Integer categoryId, YearMonth monthYear, BigDecimal limitAmount, int alertThresholdPct) {
        this.categoryId = categoryId;
        this.monthYear = monthYear;
        this.limitAmount = limitAmount;
        this.alertThresholdPct = alertThresholdPct;
    }

    public Budget(int id, Integer categoryId, String categoryName, YearMonth monthYear,
                  BigDecimal limitAmount, int alertThresholdPct) {
        this.id = id;
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.monthYear = monthYear;
        this.limitAmount = limitAmount;
        this.alertThresholdPct = alertThresholdPct;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Integer getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Integer categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public YearMonth getMonthYear() {
        return monthYear;
    }

    public void setMonthYear(YearMonth monthYear) {
        this.monthYear = monthYear;
    }

    public BigDecimal getLimitAmount() {
        return limitAmount;
    }

    public void setLimitAmount(BigDecimal limitAmount) {
        this.limitAmount = limitAmount;
    }

    public int getAlertThresholdPct() {
        return alertThresholdPct;
    }

    public void setAlertThresholdPct(int alertThresholdPct) {
        this.alertThresholdPct = alertThresholdPct;
    }

    public boolean isOverallBudget() {
        return categoryId == null;
    }
}

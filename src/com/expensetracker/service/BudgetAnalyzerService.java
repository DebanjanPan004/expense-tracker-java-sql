package com.expensetracker.service;

import com.expensetracker.dao.BudgetDao;
import com.expensetracker.dao.ExpenseDao;
import com.expensetracker.model.Budget;
import com.expensetracker.model.BudgetAlert;
import com.expensetracker.model.Expense;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Performs spending aggregations and budget threshold analysis using the Java Streams API.
 */
public class BudgetAnalyzerService {
    private final ExpenseDao expenseDao;
    private final BudgetDao budgetDao;

    public BudgetAnalyzerService(ExpenseDao expenseDao, BudgetDao budgetDao) {
        this.expenseDao = expenseDao;
        this.budgetDao = budgetDao;
    }

    public BigDecimal getMonthlyTotal(YearMonth month) throws SQLException {
        return expenseDao.findByMonth(month).stream()
                .map(Expense::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Groups expenses for the given month by category and sorts highest spend first.
     */
    public Map<String, Double> getCategoryBreakdown(YearMonth month) throws SQLException {
        Map<String, Double> grouped = expenseDao.findByMonth(month).stream()
                .collect(Collectors.groupingBy(
                        Expense::getCategoryName,
                        Collectors.summingDouble(e -> e.getAmount().doubleValue())
                ));

        return grouped.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue(Comparator.reverseOrder()))
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue,
                        (a, b) -> a,
                        LinkedHashMap::new
                ));
    }

    /**
     * Groups expenses for the given month by payment method.
     */
    public Map<String, Double> getPaymentMethodBreakdown(YearMonth month) throws SQLException {
        return expenseDao.findByMonth(month).stream()
                .collect(Collectors.groupingBy(
                        Expense::getPaymentMethod,
                        Collectors.summingDouble(e -> e.getAmount().doubleValue())
                ));
    }

    /**
     * Aggregates all historical expenses by YearMonth in chronological order.
     */
    public Map<YearMonth, Double> getMonthlyTrend() throws SQLException {
        return expenseDao.findAll().stream()
                .collect(Collectors.groupingBy(
                        e -> YearMonth.from(e.getExpenseDate()),
                        TreeMap::new,
                        Collectors.summingDouble(e -> e.getAmount().doubleValue())
                ));
    }

    /**
     * Evaluates all budgets configured for the month against actual expenses.
     */
    public List<BudgetAlert> evaluateBudgets(YearMonth month) throws SQLException {
        List<Expense> monthlyExpenses = expenseDao.findByMonth(month);
        List<Budget> budgets = budgetDao.findByMonth(month);

        BigDecimal totalSpent = monthlyExpenses.stream()
                .map(Expense::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<Integer, BigDecimal> spentByCategoryId = monthlyExpenses.stream()
                .collect(Collectors.groupingBy(
                        Expense::getCategoryId,
                        Collectors.mapping(
                                Expense::getAmount,
                                Collectors.reducing(BigDecimal.ZERO, BigDecimal::add)
                        )
                ));

        return budgets.stream()
                .map(budget -> buildAlert(budget, totalSpent, spentByCategoryId))
                .collect(Collectors.toList());
    }

    private BudgetAlert buildAlert(Budget budget, BigDecimal totalSpent, Map<Integer, BigDecimal> spentByCategoryId) {
        BigDecimal spent = budget.isOverallBudget()
                ? totalSpent
                : spentByCategoryId.getOrDefault(budget.getCategoryId(), BigDecimal.ZERO);

        double pct = spent.multiply(BigDecimal.valueOf(100))
                .divide(budget.getLimitAmount(), 2, RoundingMode.HALF_UP)
                .doubleValue();

        BudgetAlert.Status status;
        if (pct >= 100.0) {
            status = BudgetAlert.Status.EXCEEDED;
        } else if (pct >= budget.getAlertThresholdPct()) {
            status = BudgetAlert.Status.WARNING;
        } else {
            status = BudgetAlert.Status.OK;
        }

        return new BudgetAlert(budget, spent, pct, status);
    }
}

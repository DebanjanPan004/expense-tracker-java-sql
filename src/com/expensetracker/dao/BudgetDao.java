package com.expensetracker.dao;

import com.expensetracker.config.DatabaseConfig;
import com.expensetracker.model.Budget;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for monthly budgets (overall and category-specific) in MySQL.
 */
public class BudgetDao {

    public void upsert(Budget budget) throws SQLException {
        Integer existingId = findExistingId(budget.getCategoryId(), budget.getMonthYear());
        if (existingId != null) {
            String updateSql = "UPDATE budgets SET limit_amount = ?, alert_threshold_pct = ? WHERE id = ?";
            try (Connection conn = DatabaseConfig.getConnection();
                 PreparedStatement ps = conn.prepareStatement(updateSql)) {
                ps.setBigDecimal(1, budget.getLimitAmount());
                ps.setInt(2, budget.getAlertThresholdPct());
                ps.setInt(3, existingId);
                ps.executeUpdate();
                budget.setId(existingId);
            }
        } else {
            String insertSql = "INSERT INTO budgets (category_id, month_year, limit_amount, alert_threshold_pct) " +
                               "VALUES (?, ?, ?, ?)";
            try (Connection conn = DatabaseConfig.getConnection();
                 PreparedStatement ps = conn.prepareStatement(insertSql)) {
                if (budget.getCategoryId() == null) {
                    ps.setNull(1, Types.INTEGER);
                } else {
                    ps.setInt(1, budget.getCategoryId());
                }
                ps.setString(2, budget.getMonthYear().toString());
                ps.setBigDecimal(3, budget.getLimitAmount());
                ps.setInt(4, budget.getAlertThresholdPct());
                ps.executeUpdate();
            }
        }
    }

    public List<Budget> findByMonth(YearMonth monthYear) throws SQLException {
        String sql = "SELECT b.id, b.category_id, c.name AS category_name, b.month_year, " +
                     "b.limit_amount, b.alert_threshold_pct " +
                     "FROM budgets b " +
                     "LEFT JOIN categories c ON b.category_id = c.id " +
                     "WHERE b.month_year = ? " +
                     "ORDER BY (b.category_id IS NOT NULL), c.name";
        List<Budget> budgets = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, monthYear.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Integer catId = rs.getObject("category_id") != null ? rs.getInt("category_id") : null;
                    budgets.add(new Budget(
                            rs.getInt("id"),
                            catId,
                            rs.getString("category_name"),
                            YearMonth.parse(rs.getString("month_year")),
                            rs.getBigDecimal("limit_amount"),
                            rs.getInt("alert_threshold_pct")
                    ));
                }
            }
        }
        return budgets;
    }

    private Integer findExistingId(Integer categoryId, YearMonth monthYear) throws SQLException {
        String sql = categoryId == null
                ? "SELECT id FROM budgets WHERE category_id IS NULL AND month_year = ?"
                : "SELECT id FROM budgets WHERE category_id = ? AND month_year = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (categoryId == null) {
                ps.setString(1, monthYear.toString());
            } else {
                ps.setInt(1, categoryId);
                ps.setString(2, monthYear.toString());
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("id");
                }
            }
        }
        return null;
    }
}

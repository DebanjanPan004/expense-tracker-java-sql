package com.expensetracker.dao;

import com.expensetracker.config.DatabaseConfig;
import com.expensetracker.model.Expense;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for CRUD and filtered queries on expenses in MySQL.
 */
public class ExpenseDao {

    private static final String BASE_SELECT =
            "SELECT e.id, e.amount, e.category_id, c.name AS category_name, " +
            "e.description, e.expense_date, e.payment_method " +
            "FROM expenses e " +
            "JOIN categories c ON e.category_id = c.id ";

    public Expense create(Expense expense) throws SQLException {
        String sql = "INSERT INTO expenses (amount, category_id, description, expense_date, payment_method) " +
                     "VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setBigDecimal(1, expense.getAmount());
            ps.setInt(2, expense.getCategoryId());
            ps.setString(3, expense.getDescription());
            ps.setDate(4, Date.valueOf(expense.getExpenseDate()));
            ps.setString(5, expense.getPaymentMethod());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    expense.setId(keys.getInt(1));
                }
            }
        }
        return expense;
    }

    public List<Expense> findAll() throws SQLException {
        String sql = BASE_SELECT + "ORDER BY e.expense_date DESC, e.id DESC";
        return queryList(sql, ps -> {});
    }

    public List<Expense> findByMonth(YearMonth month) throws SQLException {
        String sql = BASE_SELECT +
                     "WHERE e.expense_date >= ? AND e.expense_date <= ? " +
                     "ORDER BY e.expense_date DESC, e.id DESC";
        return queryList(sql, ps -> {
            ps.setDate(1, Date.valueOf(month.atDay(1)));
            ps.setDate(2, Date.valueOf(month.atEndOfMonth()));
        });
    }

    public List<Expense> findByCategory(int categoryId) throws SQLException {
        String sql = BASE_SELECT + "WHERE e.category_id = ? ORDER BY e.expense_date DESC, e.id DESC";
        return queryList(sql, ps -> ps.setInt(1, categoryId));
    }

    public boolean deleteById(int id) throws SQLException {
        String sql = "DELETE FROM expenses WHERE id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    private List<Expense> queryList(String sql, StatementPreparer preparer) throws SQLException {
        List<Expense> results = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            preparer.prepare(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
            }
        }
        return results;
    }

    private Expense mapRow(ResultSet rs) throws SQLException {
        return new Expense(
                rs.getInt("id"),
                rs.getBigDecimal("amount"),
                rs.getInt("category_id"),
                rs.getString("category_name"),
                rs.getString("description"),
                rs.getDate("expense_date").toLocalDate(),
                rs.getString("payment_method")
        );
    }

    @FunctionalInterface
    private interface StatementPreparer {
        void prepare(PreparedStatement ps) throws SQLException;
    }
}

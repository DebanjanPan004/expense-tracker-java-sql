package com.expensetracker.cli;

import com.expensetracker.dao.BudgetDao;
import com.expensetracker.dao.CategoryDao;
import com.expensetracker.dao.ExpenseDao;
import com.expensetracker.model.Budget;
import com.expensetracker.model.BudgetAlert;
import com.expensetracker.model.Category;
import com.expensetracker.model.Expense;
import com.expensetracker.service.BudgetAnalyzerService;
import com.expensetracker.service.CsvExportService;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Scanner;

/**
 * Interactive CLI entry point for the Expense Tracker & Budget Analyzer.
 */
public class ExpenseTrackerApp {
    private final Scanner scanner = new Scanner(System.in);
    private final CategoryDao categoryDao = new CategoryDao();
    private final ExpenseDao expenseDao = new ExpenseDao();
    private final BudgetDao budgetDao = new BudgetDao();
    private final BudgetAnalyzerService analyzer = new BudgetAnalyzerService(expenseDao, budgetDao);
    private final CsvExportService csvExporter = new CsvExportService();

    public static void main(String[] args) {
        new ExpenseTrackerApp().run();
    }

    public void run() {
        System.out.println("============================================");
        System.out.println("   Expense Tracker & Budget Analyzer (SQL)  ");
        System.out.println("============================================");

        while (true) {
            printMenu();
            String choice = prompt("Choose an option: ");
            try {
                switch (choice) {
                    case "1" -> addExpense();
                    case "2" -> viewExpenses();
                    case "3" -> deleteExpense();
                    case "4" -> setBudget();
                    case "5" -> viewBudgetAlerts();
                    case "6" -> viewAnalytics();
                    case "7" -> exportCsv();
                    case "8" -> addCategory();
                    case "0" -> {
                        System.out.println("Goodbye!");
                        return;
                    }
                    default -> System.out.println("Invalid option. Please try again.");
                }
            } catch (SQLException e) {
                System.err.println("Database error: " + e.getMessage());
            } catch (Exception e) {
                System.err.println("Error: " + e.getMessage());
            }
            System.out.println();
        }
    }

    private void printMenu() {
        System.out.println("--- Main Menu ---");
        System.out.println("1. Add Expense");
        System.out.println("2. View Expenses");
        System.out.println("3. Delete Expense");
        System.out.println("4. Set Monthly Budget");
        System.out.println("5. View Budget Alerts");
        System.out.println("6. Monthly & Category Analytics (Streams)");
        System.out.println("7. Export Monthly Report to CSV");
        System.out.println("8. Add New Category");
        System.out.println("0. Exit");
    }

    private void addExpense() throws SQLException {
        List<Category> categories = categoryDao.findAll();
        if (categories.isEmpty()) {
            System.out.println("No categories found. Please add one first.");
            return;
        }
        System.out.println("Categories:");
        categories.forEach(c -> System.out.println("  " + c));

        int categoryId = promptInt("Category ID: ");
        Optional<Category> selected = categoryDao.findById(categoryId);
        if (selected.isEmpty()) {
            System.out.println("Category ID not found.");
            return;
        }

        BigDecimal amount = promptPositiveAmount("Amount: ");
        String description = prompt("Description: ");
        LocalDate date = promptDate("Date (YYYY-MM-DD, leave blank for today): ");
        String paymentMethod = prompt("Payment Method (UPI/Card/Cash/NetBanking, default UPI): ");
        if (paymentMethod.isBlank()) {
            paymentMethod = "UPI";
        }

        Expense expense = new Expense(amount, categoryId, description, date, paymentMethod);
        expenseDao.create(expense);
        System.out.println("Expense saved with ID: " + expense.getId());

        // Immediately check budget alerts for that expense's month
        YearMonth month = YearMonth.from(date);
        List<BudgetAlert> alerts = analyzer.evaluateBudgets(month);
        for (BudgetAlert alert : alerts) {
            if (alert.getStatus() != BudgetAlert.Status.OK) {
                printAlertLine(alert);
            }
        }
    }

    private void viewExpenses() throws SQLException {
        System.out.println("Filter: 1) All  2) By Month (YYYY-MM)  3) By Category");
        String filter = prompt("Select filter: ");
        List<Expense> expenses;

        switch (filter) {
            case "1" -> expenses = expenseDao.findAll();
            case "2" -> {
                YearMonth ym = promptYearMonth("Month (YYYY-MM, blank for current): ");
                expenses = expenseDao.findByMonth(ym);
            }
            case "3" -> {
                categoryDao.findAll().forEach(c -> System.out.println("  " + c));
                int catId = promptInt("Category ID: ");
                expenses = expenseDao.findByCategory(catId);
            }
            default -> {
                System.out.println("Invalid filter.");
                return;
            }
        }

        if (expenses.isEmpty()) {
            System.out.println("No expenses found.");
            return;
        }

        System.out.printf("%-4s %-12s %-14s %-26s %-12s %10s%n",
                "ID", "Date", "Category", "Description", "Method", "Amount");
        System.out.println("----------------------------------------------------------------------------------");
        for (Expense e : expenses) {
            System.out.printf("%-4d %-12s %-14s %-26s %-12s %10.2f%n",
                    e.getId(),
                    e.getExpenseDate(),
                    truncate(e.getCategoryName(), 14),
                    truncate(e.getDescription(), 26),
                    truncate(e.getPaymentMethod(), 12),
                    e.getAmount().doubleValue());
        }
    }

    private void deleteExpense() throws SQLException {
        int id = promptInt("Enter Expense ID to delete: ");
        if (expenseDao.deleteById(id)) {
            System.out.println("Expense #" + id + " deleted.");
        } else {
            System.out.println("Expense #" + id + " not found.");
        }
    }

    private void setBudget() throws SQLException {
        YearMonth month = promptYearMonth("Month (YYYY-MM, blank for current): ");
        System.out.println("0: OVERALL Monthly Budget");
        categoryDao.findAll().forEach(c -> System.out.println(c.getId() + ": " + c.getName()));

        int catChoice = promptInt("Select Category ID (or 0 for OVERALL): ");
        Integer categoryId = catChoice == 0 ? null : catChoice;

        if (categoryId != null && categoryDao.findById(categoryId).isEmpty()) {
            System.out.println("Invalid Category ID.");
            return;
        }

        BigDecimal limit = promptPositiveAmount("Monthly Limit Amount: ");
        String thresholdStr = prompt("Alert Threshold % (default 80): ");
        int threshold = thresholdStr.isBlank() ? 80 : Integer.parseInt(thresholdStr.trim());
        if (threshold < 1 || threshold > 100) {
            System.out.println("Threshold must be between 1 and 100.");
            return;
        }

        budgetDao.upsert(new Budget(categoryId, month, limit, threshold));
        System.out.println("Budget saved for " + month + ".");
    }

    private void viewBudgetAlerts() throws SQLException {
        YearMonth month = promptYearMonth("Month (YYYY-MM, blank for current): ");
        List<BudgetAlert> alerts = analyzer.evaluateBudgets(month);
        if (alerts.isEmpty()) {
            System.out.println("No budgets configured for " + month + ".");
            return;
        }
        System.out.println("--- Budget Status for " + month + " ---");
        alerts.forEach(this::printAlertLine);
    }

    private void viewAnalytics() throws SQLException {
        YearMonth month = promptYearMonth("Month to analyze (YYYY-MM, blank for current): ");
        BigDecimal total = analyzer.getMonthlyTotal(month);
        System.out.printf("%nTotal Spend for %s: %.2f%n", month, total.doubleValue());

        Map<String, Double> byCategory = analyzer.getCategoryBreakdown(month);
        System.out.println("\nCategory Breakdown:");
        if (byCategory.isEmpty()) {
            System.out.println("  (no expenses)");
        } else {
            byCategory.forEach((cat, amt) -> {
                double pct = total.doubleValue() > 0 ? (amt / total.doubleValue()) * 100.0 : 0.0;
                System.out.printf("  %-15s : %10.2f (%.1f%%)%n", cat, amt, pct);
            });
        }

        Map<String, Double> byMethod = analyzer.getPaymentMethodBreakdown(month);
        System.out.println("\nPayment Method Breakdown:");
        if (byMethod.isEmpty()) {
            System.out.println("  (no expenses)");
        } else {
            byMethod.forEach((method, amt) -> System.out.printf("  %-15s : %10.2f%n", method, amt));
        }

        Map<YearMonth, Double> trend = analyzer.getMonthlyTrend();
        System.out.println("\nHistorical Monthly Trend:");
        trend.forEach((ym, amt) -> System.out.printf("  %s : %10.2f%n", ym, amt));
    }

    private void exportCsv() throws SQLException, IOException {
        YearMonth month = promptYearMonth("Month to export (YYYY-MM, blank for current): ");
        List<Expense> expenses = expenseDao.findByMonth(month);
        if (expenses.isEmpty()) {
            System.out.println("No expenses found for " + month + " to export.");
            return;
        }
        Map<String, Double> breakdown = analyzer.getCategoryBreakdown(month);
        Path exported = csvExporter.exportMonthlyExpenses(month, expenses, breakdown);
        System.out.println("Exported report to: " + exported.toAbsolutePath());
    }

    private void addCategory() throws SQLException {
        String name = prompt("New category name: ");
        if (name.isBlank()) {
            System.out.println("Category name cannot be empty.");
            return;
        }
        Category created = categoryDao.create(name);
        System.out.println("Created category: " + created);
    }

    private void printAlertLine(BudgetAlert alert) {
        String prefix = switch (alert.getStatus()) {
            case EXCEEDED -> "[EXCEEDED]";
            case WARNING -> "[WARNING] ";
            case OK -> "[OK]      ";
        };
        System.out.printf("%s %-14s | Spent: %9.2f / Limit: %9.2f (%.1f%%)%n",
                prefix,
                alert.getScopeLabel(),
                alert.getSpentAmount().doubleValue(),
                alert.getBudget().getLimitAmount().doubleValue(),
                alert.getUsagePercentage());
    }

    private String prompt(String label) {
        System.out.print(label);
        return scanner.nextLine().trim();
    }

    private int promptInt(String label) {
        while (true) {
            try {
                return Integer.parseInt(prompt(label));
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid integer.");
            }
        }
    }

    private BigDecimal promptPositiveAmount(String label) {
        while (true) {
            try {
                BigDecimal val = new BigDecimal(prompt(label));
                if (val.compareTo(BigDecimal.ZERO) > 0) {
                    return val;
                }
                System.out.println("Amount must be greater than 0.");
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid decimal number.");
            }
        }
    }

    private LocalDate promptDate(String label) {
        while (true) {
            String raw = prompt(label);
            if (raw.isBlank()) {
                return LocalDate.now();
            }
            try {
                return LocalDate.parse(raw);
            } catch (DateTimeParseException e) {
                System.out.println("Invalid date format. Use YYYY-MM-DD.");
            }
        }
    }

    private YearMonth promptYearMonth(String label) {
        while (true) {
            String raw = prompt(label);
            if (raw.isBlank()) {
                return YearMonth.now();
            }
            try {
                return YearMonth.parse(raw);
            } catch (DateTimeParseException e) {
                System.out.println("Invalid month format. Use YYYY-MM.");
            }
        }
    }

    private String truncate(String s, int maxLen) {
        if (s == null) return "";
        return s.length() <= maxLen ? s : s.substring(0, maxLen - 3) + "...";
    }
}

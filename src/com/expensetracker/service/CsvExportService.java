package com.expensetracker.service;

import com.expensetracker.model.Expense;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

/**
 * Exports expense records and category summaries to CSV files.
 */
public class CsvExportService {
    private static final String EXPORT_DIR = "exports";

    public Path exportMonthlyExpenses(YearMonth month, List<Expense> expenses, Map<String, Double> categoryBreakdown)
            throws IOException {
        Path dir = Paths.get(EXPORT_DIR);
        Files.createDirectories(dir);

        Path outputFile = dir.resolve("expenses_" + month + ".csv");
        try (BufferedWriter writer = Files.newBufferedWriter(outputFile, StandardCharsets.UTF_8)) {
            writer.write("ID,Date,Category,Description,Payment Method,Amount");
            writer.newLine();

            for (Expense e : expenses) {
                writer.write(String.format("%d,%s,%s,%s,%s,%.2f",
                        e.getId(),
                        e.getExpenseDate(),
                        escapeCsv(e.getCategoryName()),
                        escapeCsv(e.getDescription()),
                        escapeCsv(e.getPaymentMethod()),
                        e.getAmount().doubleValue()));
                writer.newLine();
            }

            if (!categoryBreakdown.isEmpty()) {
                writer.newLine();
                writer.write("Category Summary,Total Amount");
                writer.newLine();
                for (Map.Entry<String, Double> entry : categoryBreakdown.entrySet()) {
                    writer.write(String.format("%s,%.2f", escapeCsv(entry.getKey()), entry.getValue()));
                    writer.newLine();
                }
            }
        }
        return outputFile;
    }

    private String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}

# Expense Tracker & Budget Analyzer (Java + MySQL)

A layered Java CLI application backed by **MySQL 8.0** and **JDBC** for tracking personal expenses, configuring monthly budgets with threshold alerts, analyzing spending patterns with the **Java Streams API**, and exporting monthly reports to **CSV**.

## Key Features
- **Normalized MySQL Schema:** `categories`, `expenses`, and `budgets` tables with foreign keys, check constraints, and indexes.
- **JDBC DAO Layer:** Clean separation of concerns (`CategoryDao`, `ExpenseDao`, `BudgetDao`) using `PreparedStatement` and `try-with-resources`.
- **Budget Threshold Alerts:** Configure overall monthly budgets or category-specific limits with customizable warning thresholds (e.g., 80%), triggering `[WARNING]` and `[EXCEEDED]` alerts automatically when expenses are added.
- **Streams-Powered Analytics:** Category breakdown (`groupingBy`, `summingDouble`), payment-method breakdown, and chronological multi-month spending trends.
- **CSV Export:** Exports monthly expenses and category summaries to `exports/expenses_<YYYY-MM>.csv`.

## Project Structure
```text
├── config/
│   ├── db.properties          # Local DB credentials (gitignored)
│   └── db.properties.example  # Template for GitHub
├── lib/
│   └── mysql-connector-j-8.4.0.jar
├── sql/
│   ├── schema.sql             # Database & table definitions
│   └── seed.sql               # Sample categories, expenses, and budgets
├── src/com/expensetracker/
│   ├── cli/ExpenseTrackerApp.java
│   ├── config/DatabaseConfig.java
│   ├── dao/{CategoryDao,ExpenseDao,BudgetDao}.java
│   ├── model/{Budget,BudgetAlert,Category,Expense}.java
│   └── service/{BudgetAnalyzerService,CsvExportService}.java
└── run.ps1
```

## Setup & Run
1. **Create the database and seed sample data:**
   ```powershell
   Get-Content sql\schema.sql -Raw | mysql -u root -p
   Get-Content sql\seed.sql -Raw | mysql -u root -p
   ```
2. **Configure credentials:**
   Copy `config/db.properties.example` to `config/db.properties` and set your MySQL password (or set `DB_URL`, `DB_USER`, `DB_PASSWORD` environment variables).
3. **Compile and run:**
   ```powershell
   .\run.ps1
   ```

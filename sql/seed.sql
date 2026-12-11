USE expense_tracker_db;

INSERT IGNORE INTO categories (name) VALUES
('Food'),
('Transport'),
('Utilities'),
('Entertainment'),
('Shopping'),
('Health'),
('Education'),
('Other');

-- Seed sample expenses for 2026-12 and 2026-11 if table is empty
INSERT INTO expenses (amount, category_id, description, expense_date, payment_method)
SELECT * FROM (
    SELECT 450.00 AS amount, (SELECT id FROM categories WHERE name = 'Food') AS category_id, 'Grocery & vegetables' AS description, '2026-12-02' AS expense_date, 'UPI' AS payment_method
    UNION ALL SELECT 180.00, (SELECT id FROM categories WHERE name = 'Transport'), 'Metro card recharge', '2026-12-03', 'Card'
    UNION ALL SELECT 1250.00, (SELECT id FROM categories WHERE name = 'Utilities'), 'Electricity bill', '2026-12-05', 'NetBanking'
    UNION ALL SELECT 620.00, (SELECT id FROM categories WHERE name = 'Food'), 'Dinner with friends', '2026-12-07', 'UPI'
    UNION ALL SELECT 899.00, (SELECT id FROM categories WHERE name = 'Shopping'), 'Wireless mouse', '2026-12-08', 'Card'
    UNION ALL SELECT 350.00, (SELECT id FROM categories WHERE name = 'Entertainment'), 'Movie tickets', '2026-12-09', 'UPI'
    UNION ALL SELECT 500.00, (SELECT id FROM categories WHERE name = 'Health'), 'Pharmacy & vitamins', '2026-12-10', 'Cash'
    UNION ALL SELECT 750.00, (SELECT id FROM categories WHERE name = 'Education'), 'Java system design book', '2026-11-18', 'Card'
    UNION ALL SELECT 410.00, (SELECT id FROM categories WHERE name = 'Food'), 'Lunch & coffee', '2026-11-22', 'UPI'
) AS tmp
WHERE NOT EXISTS (SELECT 1 FROM expenses LIMIT 1);

-- Seed sample budgets for 2026-12 if table is empty
INSERT INTO budgets (category_id, month_year, limit_amount, alert_threshold_pct)
SELECT * FROM (
    SELECT NULL AS category_id, '2026-12' AS month_year, 5000.00 AS limit_amount, 80 AS alert_threshold_pct
    UNION ALL SELECT (SELECT id FROM categories WHERE name = 'Food'), '2026-12', 1200.00, 80
    UNION ALL SELECT (SELECT id FROM categories WHERE name = 'Shopping'), '2026-12', 1000.00, 80
) AS tmp
WHERE NOT EXISTS (SELECT 1 FROM budgets LIMIT 1);

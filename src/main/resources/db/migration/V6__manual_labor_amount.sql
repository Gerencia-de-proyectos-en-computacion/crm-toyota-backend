ALTER TABLE quotes ADD COLUMN manual_labor_amount NUMERIC(12, 2) NOT NULL DEFAULT 0.00;
ALTER TABLE quotes ADD CONSTRAINT chk_quotes_manual_labor_non_negative CHECK (manual_labor_amount >= 0);

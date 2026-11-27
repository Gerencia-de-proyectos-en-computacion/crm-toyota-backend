ALTER TABLE parts ADD COLUMN automatic_labor_rate_id BIGINT REFERENCES labor_rates(id);
ALTER TABLE quote_items ADD COLUMN automatic_labor BOOLEAN NOT NULL DEFAULT FALSE;
INSERT INTO labor_rates (code, service_name, estimated_hours, interval_km, price_igv, active) VALUES
('MO-AUTO-ACEITE', 'Cambio de aceite y/o filtro de aceite', 0.50, NULL, 35.00, TRUE),
('MO-AUTO-DIESEL', 'Cambio de aceite diésel', 0.75, NULL, 50.00, TRUE),
('MO-AUTO-AIRE', 'Cambio de filtro de aire', 0.25, NULL, 15.00, TRUE),
('MO-AUTO-CABINA', 'Cambio de filtro de cabina', 0.25, NULL, 20.00, TRUE),
('MO-AUTO-BUJIAS', 'Cambio de bujías (set x4)', 0.75, NULL, 50.00, TRUE),
('MO-AUTO-COMB', 'Cambio de filtro de combustible diésel', 0.75, NULL, 45.00, TRUE),
('MO-AUTO-DOT', 'Cambio de líquido de frenos', 1.00, NULL, 60.00, TRUE);
UPDATE parts SET automatic_labor_rate_id = (SELECT id FROM labor_rates WHERE code='MO-AUTO-ACEITE') WHERE sku IN ('TOY-FIL-041','DEN-FIL-041','TOY-OIL-530');
UPDATE parts SET automatic_labor_rate_id = (SELECT id FROM labor_rates WHERE code='MO-AUTO-DIESEL') WHERE sku='TOY-OIL-154';
UPDATE parts SET automatic_labor_rate_id = (SELECT id FROM labor_rates WHERE code='MO-AUTO-AIRE') WHERE sku IN ('DEN-AIR-178','TOY-AIR-178');
UPDATE parts SET automatic_labor_rate_id = (SELECT id FROM labor_rates WHERE code='MO-AUTO-CABINA') WHERE sku='DEN-CAB-871';
UPDATE parts SET automatic_labor_rate_id = (SELECT id FROM labor_rates WHERE code='MO-AUTO-BUJIAS') WHERE sku IN ('TOY-BUJ-909','DEN-BUJ-909');
UPDATE parts SET automatic_labor_rate_id = (SELECT id FROM labor_rates WHERE code='MO-AUTO-COMB') WHERE sku IN ('TOY-FIL-0L0','DEN-FIL-0L0');
UPDATE parts SET automatic_labor_rate_id = (SELECT id FROM labor_rates WHERE code='MO-AUTO-DOT') WHERE sku='TOY-LIQ-DOT';
UPDATE parts SET automatic_labor_rate_id = (SELECT id FROM labor_rates WHERE code='MO-FREN-DEL') WHERE sku IN ('AIS-PAD-0D1','TOY-PAD-523','DEN-PAD-523');
UPDATE parts SET automatic_labor_rate_id = (SELECT id FROM labor_rates WHERE code='MO-CLU-HIL') WHERE sku='AIS-CLU-312';

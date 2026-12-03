-- Cliente y vehículo del sistema para ventas anónimas en mostrador (sin registrar datos personales)
INSERT INTO customers (document_type, document_number, full_name, phone, email, address, data_consent_accepted, data_consent_at, consent_version, created_at)
VALUES ('DNI', '00000000', 'Cliente Anónimo / Mostrador', '000000000', NULL, NULL, TRUE, CURRENT_TIMESTAMP, 'VENTA_ANONIMA_MOSTRADOR', CURRENT_TIMESTAMP);

INSERT INTO vehicles (customer_id, license_plate, special_plate, vin, model, manufacture_year, trim_version, current_mileage_km, created_at)
VALUES (
    (SELECT id FROM customers WHERE document_number = '00000000'),
    'ANON-000',
    TRUE,
    NULL,
    'Varios',
    2026,
    'Mostrador',
    0,
    CURRENT_TIMESTAMP
);

-- Segundo vehículo Toyota para cliente existente (flota 1:N) — Transportes Del Sur SAC
INSERT INTO vehicles (customer_id, license_plate, special_plate, vin, model, manufacture_year, trim_version, current_mileage_km, created_at)
VALUES (
    (SELECT id FROM customers WHERE document_number = '20512345678'),
    'G7M-214',
    FALSE,
    'JTDBB3FE9P3048192',
    'Corolla',
    2023,
    '1.8 HEV',
    24500,
    CURRENT_TIMESTAMP
);

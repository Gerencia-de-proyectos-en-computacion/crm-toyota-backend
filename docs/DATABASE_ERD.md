# Modelo de Datos (`backend-crm` — Flyway V1–V8)

Migraciones activas en `src/main/resources/db/migration/` y `src/main/java/db/migration/`:
- `V1__init_schema.sql`: Esquema relacional 3FN + índices B-Tree + secuencia `quote_number_seq`.
- `V2__seed_toyota_lima.sql`: Datos semilla Toyota Lima (marca blanca, usuarios, clientes, vehículos, 16 repuestos, tarifas, kits y cotizaciones históricas).
- `V3__add_quote_closed_at.sql`: Columna `closed_at` en `quotes` para fecha/hora exacta de atención al cerrar venta.
- `V4__automatic_labor.sql`: Columna `parts.automatic_labor_rate_id`, bandera `quote_items.automatic_labor` y 7 tarifas `MO-AUTO-*` asociadas a los 16 repuestos base.
- `V5__normalize_customer_names.java`: Normalización determinística de nombres y razones sociales existentes (`CustomerNameFormat`).
- `V6__manual_labor_amount.sql`: Columna `quotes.manual_labor_amount NUMERIC(12, 2) NOT NULL DEFAULT 0.00` con restricción `CHECK (manual_labor_amount >= 0)` para el cobro manual de mano de obra desde mostrador.
- `V7__anonymous_customer_and_multi_vehicle_seed.sql`: Perfil del sistema `Cliente Anónimo / Mostrador` (`ANON-000`) para ventas sin datos personales y segundo vehículo Toyota (`G7M-214`) para `Transportes Del Sur SAC` (demostración 1:N).
- `V8__multi_tenant_platform.sql`: Tabla `tenants` (con `subscription_plan` `BASICO`/`PRO` y `status` `ACTIVO`/`SUSPENDIDO`), cuenta maestra `SUPER_ADMIN` (`superadmin`) y columna `tenant_id` indexada en `users`, `workshop_settings`, `customers`, `vehicles`, `quotes` e `inventory_movements` para aislamiento estricto por taller.

```mermaid
erDiagram
    WORKSHOP_SETTINGS {
        bigint id PK
        varchar business_name
        varchar ruc
        varchar address
        varchar phone
    }
    USERS {
        bigint id PK
        varchar username UK
        varchar password_hash
        varchar full_name
        varchar role "ADMIN | RECEPCIONISTA | ALMACEN"
        boolean active
    }
    CUSTOMERS {
        bigint id PK
        varchar document_type "DNI | RUC"
        varchar document_number UK "B-Tree Index"
        varchar full_name "Normalizado (V5)"
        varchar phone
        varchar email
        boolean data_consent_accepted
        timestamptz data_consent_at
        varchar consent_version
    }
    VEHICLES {
        bigint id PK
        bigint customer_id FK
        varchar license_plate UK "B-Tree Index"
        boolean special_plate
        varchar model "Yaris | Corolla | Hilux | RAV4 | Avanza"
        int manufacture_year
        varchar trim_version
        int current_mileage_km
    }
    PARTS {
        bigint id PK
        varchar sku UK "B-Tree Index"
        varchar oem_reference_code "B-Tree Index"
        varchar brand "TOYOTA_OEM | DENSO | AISIN | ALTERNATIVO"
        varchar name
        varchar category
        numeric sale_price_igv
        int current_stock
        int min_stock
        bigint automatic_labor_rate_id FK "V4 Nullable"
        bigint version "Optimistic Lock"
    }
    PART_COMPATIBILITIES {
        bigint id PK
        bigint part_id FK
        varchar model
        int year_from
        int year_to
        varchar trim_version
    }
    LABOR_RATES {
        bigint id PK
        varchar code UK
        varchar service_name
        int interval_km
        numeric price_igv
    }
    MAINTENANCE_KITS {
        bigint id PK
        varchar name
        varchar model
        int interval_km
        bigint labor_rate_id FK
    }
    QUOTES {
        bigint id PK
        varchar quote_number UK "COT-2026-XXXXX"
        bigint customer_id FK
        bigint vehicle_id FK
        bigint created_by_user_id FK
        varchar status "PENDIENTE | APROBADA | CERRADA | RECHAZADA"
        varchar rejection_reason
        numeric manual_labor_amount "V6 >= 0"
        numeric discount_percent
        numeric final_total_igv
        date valid_until
        timestamptz closed_at "Fecha de atención / cierre (V3)"
    }
    QUOTE_ITEMS {
        bigint id PK
        bigint quote_id FK
        varchar item_type "PART | LABOR"
        bigint part_id FK
        bigint labor_rate_id FK
        int quantity
        numeric unit_price_igv
        boolean automatic_labor "V4"
    }
    INVENTORY_MOVEMENTS {
        bigint id PK
        bigint part_id FK
        varchar movement_type "SALIDA_COTIZACION | REINGRESO_RECHAZO | INGRESO_COMPRA"
        int quantity_delta
        varchar reference_doc
        timestamptz created_at
    }
    ML_MODEL_RUNS {
        bigint id PK
        varchar model_version
        numeric r2
        numeric wape
        numeric rmse
        numeric mape_nonzero
        numeric adi
        varchar execution_source
        timestamptz calculated_at
    }
    DEMAND_FORECASTS {
        bigint id PK
        bigint part_id FK
        bigint run_id FK
        numeric predicted_demand
        int reorder_point
        int suggested_order_qty
        numeric adi
        timestamptz calculated_at
    }
    CUSTOMERS ||--o{ VEHICLES : owns
    PARTS ||--o{ PART_COMPATIBILITIES : fits
    LABOR_RATES ||--o{ PARTS : auto_labor
    CUSTOMERS ||--o{ QUOTES : requests
    VEHICLES ||--o{ QUOTES : serviced_in
    QUOTES ||--|{ QUOTE_ITEMS : contains
    PARTS ||--o{ INVENTORY_MOVEMENTS : tracks
    PARTS ||--o{ DEMAND_FORECASTS : forecasts
    ML_MODEL_RUNS ||--o{ DEMAND_FORECASTS : produces
```

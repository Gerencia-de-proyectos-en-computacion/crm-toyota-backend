# Catálogo Oficial de Endpoints REST (`backend-crm`)

Base URL local: `http://localhost:8080` | Swagger UI: `/swagger-ui.html` | OpenAPI JSON: `/v3/api-docs`

## 1. Autenticación y Sesión de Turno (`AuthController`)
- `POST /api/v1/auth/login` *(Público)* — Valida credenciales BCrypt y emite JWT stateless de **14 horas** junto con `maxDiscountPercent` (`15` Admin, `5` Recepcionista, `0` Almacén).
- `POST /api/v1/auth/refresh` *(Autenticado)* — Renovación silenciosa (*sliding refresh*) para evitar cierres bruscos de sesión durante atención en mostrador.

## 2. Marca Blanca Configurable (`WorkshopSettingsController`)
- `GET /api/v1/workshop-settings` *(Público)* — Retorna nombre comercial (placeholder inicial `[Nombre del Taller Automotriz]`), lema, RUC, dirección, teléfono y días de vigencia.
- `PUT /api/v1/workshop-settings` *(`ADMIN`)* — Actualiza en caliente la identidad comercial reflejada en la UI y en el membrete de OpenPDF.

## 3. Clientes (Ley N.º 29733) y Vehículos Toyota (`CustomerVehicleController`)
- `GET /api/v1/customers?q=&customerType=` *(`ADMIN`, `RECEPCIONISTA`)* — Búsqueda indexada por DNI/RUC o razón social; filtro opcional `customerType=NATURAL|EMPRESA` (DNI y RUC `10` son `NATURAL`; RUC `20` es `EMPRESA`).
- `POST /api/v1/customers` *(`ADMIN`, `RECEPCIONISTA`)* — Valida DNI (8 dígitos) / RUC (11 dígitos `10`/`20`), duplicados (`409`), exige `dataConsentAccepted = true` y normaliza nombres/razones sociales con `CustomerNameFormat` (capitalización y siglas `SA`, `SAC`, `SAA`, `SRL`, `EIRL`, `SCRL`).
- `PUT /api/v1/customers/{id}` *(`ADMIN`, `RECEPCIONISTA`)* — Actualización de datos de cliente con normalización de nombre/razón social.
- `GET /api/v1/vehicles?q=&customerType=` *(`ADMIN`, `RECEPCIONISTA`)* — Buscador instantáneo POS por placa, DNI/RUC o titular con filtro opcional `customerType=NATURAL|EMPRESA`; retorna ficha del auto **incluyendo `suggestedPreventiveKit`** precargado en lote sin N+1.
- `POST /api/v1/vehicles` *(`ADMIN`, `RECEPCIONISTA`)* — Valida placa MTC (`ABC-123` o `specialPlate=true`).
- `PUT /api/v1/vehicles/{id}` *(`ADMIN`, `RECEPCIONISTA`)* — Protege contra retroceso accidental de kilometraje salvo confirmación explícita (`allowMileageOverride=true`).

## 4. Catálogo OEM/Equivalentes, Kits y Almacén (`CatalogInventoryController`)
- `GET /api/v1/parts?q=&category=&vehicleId=` *(Autenticado)* — Filtra repuestos compatibles por modelo/año/versión, calcula semáforo híbrido (`CRITICO`, `ALERTA`, `NORMAL`), adjunta `availableEquivalents` en memoria agrupados por `oem_reference_code` y expone `automaticLabor` cuando el repuesto tiene tarifa activa asociada.
- `POST /api/v1/parts` y `PUT /api/v1/parts/{id}` *(`ADMIN` exclusivo)* — Creación de repuestos y actualización de precios de venta (`salePriceIgv`), stock mínimo y `automaticLaborRateId` (ID de tarifa activa; `0` elimina asociación; `null`/omitido la conserva); preserva compatibilidades vehiculares si no se reenvían.
- `GET /api/v1/labor-rates` *(Autenticado)*, `POST /api/v1/labor-rates` y `PUT /api/v1/labor-rates/{id}` *(`ADMIN` exclusivo)* — Tarifario estándar de mano de obra con IGV incluido (incluye tarifas `MO-AUTO-*` de Flyway `V4`).
- `GET /api/v1/maintenance-kits` y `GET /api/v1/maintenance-kits/suggest?model=&mileageKm=` *(Autenticado)* — Paquetes preventivos Toyota sugeridos por kilometraje (`EXT01`), con `automaticLabor` por línea.
- `POST /api/v1/inventory/replenishments` y `GET /api/v1/inventory/movements` *(`ADMIN`, `ALMACEN`)* — Ingreso rápido de compras de stock (`EXT04`) y kardex auditable.

## 5. Cotizador Express POS y Proforma PDF (`QuoteController`)
- `GET /api/v1/quotes?status=&q=&customerType=` y `GET /api/v1/quotes/{id}` *(`ADMIN`, `RECEPCIONISTA`)* — Listado (con filtro opcional `customerType=NATURAL|EMPRESA`) y detalle incluyendo `automaticLabor`, `suggestedLabor`, `oemReferenceCode` y enlace prellenado `whatsappUrl` (`EXT02`).
- `POST /api/v1/quotes` y `PUT /api/v1/quotes/{id}` *(`ADMIN`, `RECEPCIONISTA`)* — Emisión y edición en estado `PENDIENTE` (vigencia 7 días, precios inc. IGV 18%, tope de descuento por rol). `QuoteService.reconcileAutomaticLabor` deriva automáticamente una línea de mano de obra por tarifa asociada (`automaticLabor=true`), evitando duplicados cuando ya existe tarifa manual o kit que cubra el OEM, y respetando `excludedAutoLaborRateIds` para ventas de mostrador *solo repuesto para llevar*.
- `POST /api/v1/quotes/{id}/approve` *(`ADMIN`, `RECEPCIONISTA`)* — Transacción `@Transactional` + `@Version`: si falta stock responde `409 Conflict` (`INSUFFICIENT_STOCK`) con equivalentes disponibles sin pasar a rechazada; si alcanza, descuenta stock y registra salida en kardex.
- `POST /api/v1/quotes/{id}/substitute-part` *(`ADMIN`, `RECEPCIONISTA`)* — Sustituye en 1 clic un repuesto agotado por su equivalente disponible, recalcula mano de obra automática preservando exclusiones previas (*solo repuesto*) y aprueba opcionalmente en el mismo paso.
- `POST /api/v1/quotes/{id}/reject` *(`ADMIN`, `RECEPCIONISTA`)* — Exige `rejectionReason` (`EXT03`); si venía de `APROBADA`, **reintegra atómicamente el stock** al almacén.
- `POST /api/v1/quotes/{id}/close` *(`ADMIN`, `RECEPCIONISTA`)* — Cierre comercial (`APROBADA -> CERRADA`) registrando `closedAt` (fecha y hora exacta de atención).
- `GET /api/v1/quotes/{id}/pdf` *(`ADMIN`, `RECEPCIONISTA`)* — Descarga proforma A4 en OpenPDF (`< 3s`) con marca blanca, fecha de atención/cierre cuando está `CERRADA` (zona horaria `America/Lima`) y aviso legal sin valor tributario SUNAT.

## 6. Dashboard de Pronóstico ML Batch (`ForecastDashboardController`)
- `GET /api/v1/forecasts/dashboard` *(`ADMIN`, `ALMACEN`)* — Lectura `< 500ms` desde `demand_forecasts` y `ml_model_runs`: métricas (`R2`, `WAPE`, `RMSE`, `MAPE>0`, `ADI`), KPIs de riesgo crítico/alerta, ventas perdidas por `FALTA_STOCK`, tasa de conversión y tabla priorizada de reorden.
- `POST /api/v1/forecasts/recalculate` *(`ADMIN`)* — Dispara lote hacia `MlForecastClient` (`RoutingMlForecastClient` con fallback automático a `MockMlForecastClient`) y persiste resultados en `demand_forecasts`.

## 07. Gestión de Trabajadores y Desempeño (`ADMIN`)
- `GET /api/v1/staff` — Lista trabajadores activos con conteo de ventas, monto total vendido e ingresos de stock registrados.
- `POST /api/v1/staff` — Crea un nuevo trabajador (`RECEPCIONISTA` o `ALMACEN`) con contraseña cifrada en BCrypt.
- `DELETE /api/v1/staff/{id}` — Elimina trabajador sin historial o lo desactiva (`active=false`) si posee cotizaciones históricas.
- `GET /api/v1/staff/receptionists/{id}/daily-sales?days=14` — Serie diaria de ventas (`APROBADA`/`CERRADA`) por recepcionista para gráfico visual.
- `GET /api/v1/staff/warehouse-activity?username=` — Bitácora de ingresos de stock (`INGRESO_COMPRA`) indicando qué almacenero registró cada producto.

## 08. Consola Plataforma SaaS (`SUPER_ADMIN`)
- `GET /api/v1/platform/tenants` — KPIs globales de suscripciones (`ACTIVO`, `PRO`, `BASICO`, `SUSPENDIDO`) y listado de talleres registrados.
- `POST /api/v1/platform/tenants` — Crea atómicamente un nuevo taller (`Tenant`), su configuración de marca blanca (`WorkshopSettings`), su cuenta `ADMIN` inicial y su perfil anónimo de mostrador (`ANON-XXX`).
- `PUT /api/v1/platform/tenants/{id}` — Actualiza los datos comerciales del taller y su plan de suscripción (`BASICO` / `PRO`), sincronizando `WorkshopSettings`.
- `PATCH /api/v1/platform/tenants/{id}/status` — Activa o suspende un taller; un taller `SUSPENDIDO` bloquea tanto nuevos inicios de sesión como tokens JWT activos (`403`).
- `POST /api/v1/platform/tenants/{id}/reset-admin-password` — Restablece la contraseña de la cuenta `ADMIN` principal del taller.

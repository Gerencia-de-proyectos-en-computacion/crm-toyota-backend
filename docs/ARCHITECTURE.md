# Arquitectura de `backend-crm` (Docs-as-Code)

## 1. Estilo Arquitectónico
Monolito modular limpio en **Spring Boot 3.x (Java 21)** organizado por paquetes de dominio (`auth`, `workshop`, `customer`, `catalog`, `quote`, `inventory`, `forecast`), comunicándose con PostgreSQL 16 (Supabase en nube con TDE AES-256) y consumiendo `ml-service` de forma asíncrona/batch vía `MlForecastClient`.

## 2. Decisiones Clave del Repositorio
- **Migraciones Determinísticas:** Flyway `V1`–`V5` (`src/main/resources/db/migration/` y `src/main/java/db/migration/`).
- **Concurrencia y Latencia en Mostrador (Render Free + Supabase):** Bloqueo optimista `@Version` en `Part`, transacciones `@Transactional` al aprobar o revertir cotizaciones, `Part.automaticLaborRate` en `FetchType.LAZY` con `@EntityGraph` selectivo, resolución en memoria de equivalentes OEM en `CatalogInventoryService.searchParts`, consulta escalar de OEM cubiertos por kits en `QuoteService.reconcileAutomaticLabor` (con soporte de exclusión `excludedAutoLaborRateIds` para venta solo repuesto) y homologación segura por categoría en `RoutingMlForecastClient` para SKUs creados por `ADMIN`.
- **Marca Blanca:** Configuración central `workshop_settings` consumida por el generador `QuotePdfService` (`< 3s`).
- **Cobertura de Pruebas:** Meta `>= 95%` (JaCoCo) sobre servicios y reglas de negocio con JUnit 5 + Mockito + MockMvc.

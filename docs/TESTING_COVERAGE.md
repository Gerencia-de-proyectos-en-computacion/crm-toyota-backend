# Estrategia de Pruebas y Cobertura JaCoCo (`backend-crm`)

## 1. Regla de Calidad Automatizada (`>= 95%`)
El archivo `pom.xml` incluye `jacoco-maven-plugin` con compuerta obligatoria en la fase `verify` exigiendo **`>= 95%` de cobertura de instrucciones** sobre el paquete de lógica de negocio `com.tricore.crmtoyota.service.*`.

## 2. Suites Incluidas (Última auditoría: 96.52% instrucciones en `service/*`)
1. `CrmToyotaFullFlowIntegrationTest`: Prueba integral E2E aislada (`jdbc:h2:mem:crm_toyota_e2e`) con `@SpringBootTest` + `MockMvc` + Flyway (`V1`–`V5`) validando login de los 3 roles, marca blanca, alta de clientes/autos con Ley N.º 29733, sugerencia de kit Yaris 40k km, conflicto `409` por quiebre de stock, sustitución en 1 clic por equivalente Denso, generación real de PDF `< 3s`, fecha de atención en ventas `CERRADA`, reversión `APROBADA -> RECHAZADA` reintegrando stock, reposición de almacén, bloqueo RBAC de precios (`ADMIN` exclusivo) y recálculo batch ML.
2. `ServiceEdgeCasesCoverageTest`: Pruebas exhaustivas de ramas y casos borde (mano de obra automática + exclusión explícita `excludedAutoLaborRateIds` para venta solo repuesto y preservación en sustituciones, `CustomerType` `NATURAL`/`EMPRESA`, `CustomerNameFormat`, DNI/RUC inválidos, regresión de kilometraje, topes de descuento, transiciones prohibidas de estados y umbrales del semáforo híbrido).
3. `RoutingMlForecastClientContractTest`: Contrato HTTP real con servidor embebido verificando `/predict/batch` (incluyendo SKUs semilla y SKUs creados por `ADMIN` homologados por categoría) y `/metrics` con `X-Internal-API-Key`.

## 3. Comando de Ejecución (Windows PowerShell)
```powershell
cd crm-toyota\backend-crm
.\mvnw.cmd verify -B
```
Reporte HTML generado en: `target/site/jacoco/index.html`.

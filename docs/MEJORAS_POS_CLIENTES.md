# Mejoras POS y clientes

- Flyway V4 asocia tarifas por SKU a los 16 repuestos originales e incorpora el indicador `automatic_labor` en los ítems. V5 normaliza nombres ya existentes. No se modifican los importes históricos mediante las migraciones.
- Las tarifas incluyen IGV: aceite/filtro S/ 35, diésel S/ 50, aire S/ 15, cabina S/ 20, bujías S/ 50, combustible S/ 45, líquido frenos S/ 60; se reutilizan frenos S/ 65 y embrague S/ 280. Son valores referenciales.
- POST/PUT `/api/v1/parts` acepta `automaticLaborRateId`: ID de tarifa activa, 0 elimina asociación, omitido/null conserva la asociación. GET partes devuelve `automaticLabor`. Los ítems de kits incluyen la misma información.
- POST/PUT de cotizaciones recibe repuestos, mano de obra manual y `excludedAutoLaborRateIds` opcional (permite retirar en POS la mano de obra automática para ventas solo repuesto para llevar y preservar esa exclusión al guardar, editar o sustituir equivalentes). El servidor deriva las líneas automáticas mediante consulta escalar directa de OEM cubiertos por kits (sin arrastrar todo el catálogo ni consultas N+1) y cobra una por tarifa, independientemente de cantidad. Una tarifa manual equivalente cubre el mismo servicio. Las cotizaciones históricas no editadas mantienen sus importes. Al editar una pendiente se aplican las reglas y tarifas actuales, como en el flujo original de edición.
- GET `/api/v1/customers`, `/api/v1/vehicles` y `/api/v1/quotes` admiten `customerType=NATURAL` o `EMPRESA` (omitido: todos), combinado con q y status donde corresponda. DNI y RUC 10 son naturales; RUC 20 es empresa según documentos admitidos.
- Los nombres se normalizan en alta/edición mediante capitalización por palabra, espacios y siglas societarias conocidas. Se conservan acentos ingresados.

## Validación local

Desde backend ejecutar `./mvnw test` (Windows: `mvnw.cmd test`). Realizar una copia de seguridad de PostgreSQL antes de aplicar V4/V5. Desplegar backend antes que frontend. No se requiere cambiar ML.

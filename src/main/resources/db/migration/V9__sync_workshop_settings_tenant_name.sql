-- =============================================================================
-- V9__sync_workshop_settings_tenant_name.sql
-- Sincroniza el nombre y datos fiscales del taller en workshop_settings con tenants
-- cuando workshop_settings aún conserva el placeholder genérico de V2.
-- Compatible 100% con PostgreSQL 17 (Supabase) y H2 PostgreSQL Mode.
-- =============================================================================

UPDATE workshop_settings
SET
    business_name = (SELECT t.business_name FROM tenants t WHERE t.id = workshop_settings.tenant_id),
    ruc = (SELECT t.ruc FROM tenants t WHERE t.id = workshop_settings.tenant_id),
    address = (SELECT t.address FROM tenants t WHERE t.id = workshop_settings.tenant_id),
    phone = (SELECT t.phone FROM tenants t WHERE t.id = workshop_settings.tenant_id),
    updated_at = CURRENT_TIMESTAMP
WHERE business_name = '[Nombre del Taller Automotriz]'
  AND EXISTS (SELECT 1 FROM tenants t WHERE t.id = workshop_settings.tenant_id);

package com.tricore.crmtoyota.controller;

import com.tricore.crmtoyota.dto.PlatformDtos.*;
import com.tricore.crmtoyota.service.PlatformTenantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/platform/tenants")
@PreAuthorize("hasRole('SUPER_ADMIN')")
@Tag(name = "08. Consola Plataforma SaaS (SUPER_ADMIN)", description = "Creación de talleres suscritos, cuentas administradoras maestras, planes y suspensión")
public class PlatformTenantController {

    private final PlatformTenantService service;

    public PlatformTenantController(PlatformTenantService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Listar KPIs de suscripción y talleres registrados en la plataforma")
    public PlatformDashboardResponse getDashboard() {
        return service.getDashboard();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear nuevo taller (tenant), marca blanca, cuenta ADMIN y perfil anónimo")
    public TenantSummaryResponse createTenant(@Valid @RequestBody CreateTenantRequest request) {
        return service.createTenant(request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar datos del taller y plan de suscripción")
    public TenantSummaryResponse updateTenant(
            @PathVariable Long id,
            @Valid @RequestBody UpdateTenantRequest request
    ) {
        return service.updateTenant(id, request);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Activar o suspender la suscripción de un taller")
    public TenantSummaryResponse updateTenantStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateTenantStatusRequest request
    ) {
        return service.updateTenantStatus(id, request);
    }

    @PostMapping("/{id}/reset-admin-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Resetear contraseña de la cuenta ADMIN principal de un taller")
    public void resetAdminPassword(
            @PathVariable Long id,
            @Valid @RequestBody ResetAdminPasswordRequest request
    ) {
        service.resetAdminPassword(id, request);
    }
}

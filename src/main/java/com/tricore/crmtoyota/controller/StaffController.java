package com.tricore.crmtoyota.controller;

import com.tricore.crmtoyota.dto.StaffDtos.*;
import com.tricore.crmtoyota.service.StaffService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/staff")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "07. Gestión de Trabajadores y Desempeño", description = "Administración de recepcionistas y almaceneros, ventas diarias y bitácora de ingresos de almacén")
public class StaffController {

    private final StaffService staffService;

    public StaffController(StaffService staffService) {
        this.staffService = staffService;
    }

    @GetMapping
    @Operation(summary = "Listar trabajadores activos con resumen de ventas e ingresos de stock")
    public List<StaffMemberResponse> listActiveStaff() {
        return staffService.listActiveStaff();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear nuevo trabajador (RECEPCIONISTA o ALMACEN)")
    public StaffMemberResponse createStaff(@Valid @RequestBody CreateStaffRequest request) {
        return staffService.createStaff(request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Eliminar o desactivar un trabajador (preserva historial si tiene cotizaciones)")
    public void deleteStaff(@PathVariable Long id, Authentication auth) {
        staffService.deleteStaff(id, auth.getName());
    }

    @GetMapping("/receptionists/{id}/daily-sales")
    @Operation(summary = "Obtener serie diaria de ventas (APROBADA/CERRADA) de un recepcionista para gráfico")
    public ReceptionistSalesResponse getReceptionistDailySales(
            @PathVariable Long id,
            @RequestParam(defaultValue = "14") int days
    ) {
        return staffService.getReceptionistDailySales(id, days);
    }

    @GetMapping("/warehouse-activity")
    @Operation(summary = "Listar ingresos de productos registrados por trabajadores de almacén (filtrable por usuario)")
    public List<WarehouseActivityItem> listWarehouseActivity(@RequestParam(required = false) String username) {
        return staffService.listWarehouseActivity(username);
    }
}

package com.tricore.crmtoyota.dto;

import com.tricore.crmtoyota.domain.enums.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public final class StaffDtos {
    private StaffDtos() {}

    public record StaffMemberResponse(
            Long id,
            String username,
            String fullName,
            String stationLabel,
            Role role,
            boolean active,
            OffsetDateTime createdAt,
            long salesCount,
            BigDecimal totalSalesSoles,
            long stockEntriesCount
    ) {}

    public record CreateStaffRequest(
            @NotBlank(message = "El usuario es obligatorio")
            @Size(min = 3, max = 60, message = "El usuario debe tener entre 3 y 60 caracteres")
            String username,

            @NotBlank(message = "La contraseña es obligatoria")
            @Size(min = 6, max = 100, message = "La contraseña debe tener al menos 6 caracteres")
            String password,

            @NotBlank(message = "El nombre completo es obligatorio")
            @Size(min = 2, max = 120)
            String fullName,

            @NotBlank(message = "La estación o área es obligatoria")
            @Size(min = 2, max = 50)
            String stationLabel,

            @NotNull(message = "El rol es obligatorio")
            Role role
    ) {}

    public record DailySalesPoint(
            String date,
            String label,
            long salesCount,
            BigDecimal totalAmountSoles
    ) {}

    public record ReceptionistSalesResponse(
            Long userId,
            String username,
            String fullName,
            int days,
            long totalSalesCount,
            BigDecimal totalAmountSoles,
            List<DailySalesPoint> dailySeries
    ) {}

    public record WarehouseActivityItem(
            Long movementId,
            String performedBy,
            String workerFullName,
            String sku,
            String partName,
            String movementType,
            int quantityDelta,
            int stockAfter,
            String supplierName,
            String referenceDoc,
            BigDecimal unitCost,
            OffsetDateTime createdAt
    ) {}
}

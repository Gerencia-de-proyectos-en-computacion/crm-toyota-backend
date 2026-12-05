package com.tricore.crmtoyota.dto;

import com.tricore.crmtoyota.domain.enums.SubscriptionPlan;
import com.tricore.crmtoyota.domain.enums.TenantStatus;
import jakarta.validation.constraints.*;
import java.time.OffsetDateTime;
import java.util.List;

public final class PlatformDtos {
    private PlatformDtos() {}

    public record TenantSummaryResponse(
            Long id,
            String code,
            String businessName,
            String ruc,
            String address,
            String phone,
            String email,
            SubscriptionPlan subscriptionPlan,
            TenantStatus status,
            String adminFullName,
            String adminUsername,
            long userCount,
            long quoteCount,
            OffsetDateTime createdAt
    ) {}

    public record PlatformDashboardResponse(
            long activeCount,
            long proCount,
            long basicCount,
            long suspendedCount,
            List<TenantSummaryResponse> tenants
    ) {}

    public record CreateTenantRequest(
            @NotBlank(message = "El nombre comercial es obligatorio")
            @Size(min = 2, max = 150)
            String businessName,

            @NotBlank(message = "El RUC es obligatorio")
            @Pattern(regexp = "^(10|20)\\d{9}$", message = "El RUC peruano debe tener 11 dígitos e iniciar con 10 o 20")
            String ruc,

            @NotBlank(message = "El teléfono es obligatorio")
            @Size(min = 6, max = 30)
            String phone,

            @NotBlank(message = "La dirección es obligatoria")
            @Size(min = 4, max = 250)
            String address,

            @Email(message = "Formato de correo inválido")
            @Size(max = 120)
            String email,

            @NotNull(message = "El plan de suscripción es obligatorio")
            SubscriptionPlan subscriptionPlan,

            @NotBlank(message = "El nombre completo del administrador es obligatorio")
            @Size(min = 2, max = 120)
            String adminFullName,

            @NotBlank(message = "El usuario del administrador es obligatorio")
            @Size(min = 3, max = 60)
            String adminUsername,

            @NotBlank(message = "La contraseña inicial es obligatoria")
            @Size(min = 6, max = 100, message = "La contraseña debe tener al menos 6 caracteres")
            String adminPassword,

            @Size(max = 50)
            String adminStationLabel
    ) {}

    public record UpdateTenantRequest(
            @NotBlank(message = "El nombre comercial es obligatorio")
            @Size(min = 2, max = 150)
            String businessName,

            @NotBlank(message = "El RUC es obligatorio")
            @Pattern(regexp = "^(10|20)\\d{9}$", message = "El RUC peruano debe tener 11 dígitos e iniciar con 10 o 20")
            String ruc,

            @NotBlank(message = "El teléfono es obligatorio")
            @Size(min = 6, max = 30)
            String phone,

            @NotBlank(message = "La dirección es obligatoria")
            @Size(min = 4, max = 250)
            String address,

            @Email(message = "Formato de correo inválido")
            @Size(max = 120)
            String email,

            @NotNull(message = "El plan de suscripción es obligatorio")
            SubscriptionPlan subscriptionPlan
    ) {}

    public record UpdateTenantStatusRequest(
            @NotNull(message = "El estado es obligatorio")
            TenantStatus status
    ) {}

    public record ResetAdminPasswordRequest(
            @NotBlank(message = "La nueva contraseña es obligatoria")
            @Size(min = 6, max = 100, message = "La contraseña debe tener al menos 6 caracteres")
            String newPassword
    ) {}
}

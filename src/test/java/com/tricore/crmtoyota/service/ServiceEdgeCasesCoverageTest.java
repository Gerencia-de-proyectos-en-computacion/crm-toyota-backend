package com.tricore.crmtoyota.service;

import com.tricore.crmtoyota.domain.enums.*;
import com.tricore.crmtoyota.dto.CatalogDtos.*;
import com.tricore.crmtoyota.dto.CustomerVehicleDtos.*;
import com.tricore.crmtoyota.dto.QuoteDtos.*;
import com.tricore.crmtoyota.dto.WorkshopSettingsDtos.WorkshopSettingsUpdateRequest;
import com.tricore.crmtoyota.exception.BusinessRuleException;
import com.tricore.crmtoyota.exception.DuplicateResourceException;
import com.tricore.crmtoyota.exception.ResourceNotFoundException;
import com.tricore.crmtoyota.repository.DemandForecastRepository;
import com.tricore.crmtoyota.repository.MlModelRunRepository;
import com.tricore.crmtoyota.repository.WorkshopSettingsRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ServiceEdgeCasesCoverageTest {

    @Autowired private AuthService authService;
    @Autowired private WorkshopSettingsService workshopSettingsService;
    @Autowired private WorkshopSettingsRepository workshopSettingsRepository;
    @Autowired private CustomerVehicleService customerVehicleService;
    @Autowired private CatalogInventoryService catalogInventoryService;
    @Autowired private QuoteService quoteService;
    @Autowired private QuotePdfService quotePdfService;
    @Autowired private ForecastDashboardService forecastDashboardService;
    @Autowired private DemandForecastRepository demandForecastRepository;
    @Autowired private MlModelRunRepository mlModelRunRepository;
    @Autowired private StaffService staffService;

    @Test
    void automaticLaborAndCustomerFilters() {
        var oil = new QuoteItemRequest(QuoteItemType.PART, 5L, null, 2);
        var filter = new QuoteItemRequest(QuoteItemType.PART, 1L, null, 1);
        var quote = quoteService.createQuote(new QuoteUpsertRequest(1L, 1L, 39850,
                BigDecimal.ZERO, null, List.of(oil, filter)), "recepcion");
        assertThat(quote.finalTotalIgv()).isEqualByComparingTo("410.00");
        assertThat(quote.items().stream().filter(QuoteItemResponse::automaticLabor).count()).isEqualTo(1);
        Long autoRateId = quote.items().stream()
                .filter(QuoteItemResponse::automaticLabor)
                .findFirst()
                .orElseThrow()
                .laborRateId();

        // Opt-out de mano de obra automática (venta solo repuesto para llevar)
        var partOnly = quoteService.updateQuote(quote.id(), new QuoteUpsertRequest(1L, 1L, 39850,
                BigDecimal.ZERO, null, List.of(oil, filter), List.of(autoRateId)), "recepcion");
        assertThat(partOnly.finalTotalIgv()).isEqualByComparingTo("375.00");
        assertThat(partOnly.items()).noneMatch(QuoteItemResponse::automaticLabor);

        // Al sustituir repuesto en proforma con opt-out previo, no se reinyecta mano de obra automática
        var substitutedPartOnly = quoteService.substitutePartInQuote(quote.id(),
                new SubstitutePartRequest(1L, 2L, false), "recepcion");
        assertThat(substitutedPartOnly.items()).noneMatch(QuoteItemResponse::automaticLabor);
        assertThat(substitutedPartOnly.finalTotalIgv()).isEqualByComparingTo("366.00");

        // Volver a guardar sin exclusiones restaura la mano de obra automática; luego sustituir la conserva
        var restored = quoteService.updateQuote(quote.id(), new QuoteUpsertRequest(1L, 1L, 39850,
                BigDecimal.ZERO, null, List.of(oil, new QuoteItemRequest(QuoteItemType.PART, 1L, null, 1))), "recepcion");
        assertThat(restored.items().stream().filter(QuoteItemResponse::automaticLabor).count()).isEqualTo(1);
        var substitutedWithAuto = quoteService.substitutePartInQuote(quote.id(),
                new SubstitutePartRequest(1L, 2L, false), "recepcion");
        assertThat(substitutedWithAuto.items().stream().filter(QuoteItemResponse::automaticLabor).count()).isEqualTo(1);

        var kit = new QuoteItemRequest(QuoteItemType.LABOR, null, 3L, 1);
        var withKit = quoteService.updateQuote(quote.id(), new QuoteUpsertRequest(1L, 1L, 39850,
                BigDecimal.ZERO, null, List.of(oil, filter, kit)), "recepcion");
        assertThat(withKit.finalTotalIgv()).isEqualByComparingTo("455.00");
        assertThat(withKit.items()).noneMatch(QuoteItemResponse::automaticLabor);
        assertThat(CustomerNameFormat.normalize("  jOrGe   chipoco  ", false)).isEqualTo("Jorge Chipoco");
        assertThat(CustomerNameFormat.normalize("transportes lima s.a.c.", true)).isEqualTo("Transportes Lima S.A.C.");
        assertThat(customerVehicleService.listCustomers(null, CustomerType.EMPRESA))
                .isNotEmpty().allMatch(c -> c.documentNumber().startsWith("20"));
        assertThat(customerVehicleService.searchVehiclesForPos(null, CustomerType.NATURAL))
                .isNotEmpty().allMatch(v -> !v.customerDocumentNumber().startsWith("20"));
        assertThat(customerVehicleService.searchVehiclesForPos("inexistente-zzz", CustomerType.EMPRESA)).isEmpty();
        assertThat(quoteService.listQuotes(null, null, CustomerType.EMPRESA))
                .isNotEmpty().allMatch(q -> q.customerDocumentNumber().startsWith("20"));

        // Mano de obra manual en POS: permite S/ 0.00 (sin inyectar MO automática), permite > 0 y rechaza negativos
        var manualZero = quoteService.createQuote(new QuoteUpsertRequest(1L, 1L, 39850,
                BigDecimal.ZERO, null, List.of(oil), List.of(), BigDecimal.ZERO), "recepcion");
        assertThat(manualZero.manualLaborAmount()).isEqualByComparingTo("0.00");
        assertThat(manualZero.items()).noneMatch(QuoteItemResponse::automaticLabor);
        assertThat(manualZero.finalTotalIgv()).isEqualByComparingTo("330.00");

        var manualPositive = quoteService.updateQuote(manualZero.id(), new QuoteUpsertRequest(1L, 1L, 39850,
                BigDecimal.ZERO, null, List.of(oil), List.of(), new BigDecimal("70.00")), "recepcion");
        assertThat(manualPositive.manualLaborAmount()).isEqualByComparingTo("70.00");
        assertThat(manualPositive.finalTotalIgv()).isEqualByComparingTo("400.00");
        assertThat(manualPositive.whatsappUrl()).contains("Mano+de+obra");

        assertThatThrownBy(() -> quoteService.createQuote(new QuoteUpsertRequest(1L, 1L, 39850,
                BigDecimal.ZERO, null, List.of(oil), List.of(), new BigDecimal("-1.00")), "recepcion"))
                .isInstanceOf(BusinessRuleException.class);

        // Aprobación sin stock registrado cuando el trabajador confirma físicamente (allowWithoutStock=true)
        var outOfStockQuote = quoteService.createQuote(new QuoteUpsertRequest(1L, 1L, 39850,
                BigDecimal.ZERO, null, List.of(new QuoteItemRequest(QuoteItemType.PART, 6L, null, 1)), List.of(), BigDecimal.ZERO), "recepcion");
        assertThatThrownBy(() -> quoteService.approveQuote(outOfStockQuote.id(), "recepcion"))
                .isInstanceOf(com.tricore.crmtoyota.exception.InsufficientStockException.class);
        var forcedApproved = quoteService.approveQuote(outOfStockQuote.id(), "recepcion", true);
        assertThat(forcedApproved.status()).isEqualTo(QuoteStatus.APROBADA);

        // Gestión de trabajadores ADMIN: crear, consultar ventas diarias, ingresos de almacén y eliminar
        var newRec = staffService.createStaff(new com.tricore.crmtoyota.dto.StaffDtos.CreateStaffRequest(
                "rec_nuevo", "Toyota2026!", "ana torres", "Caja 03", Role.RECEPCIONISTA));
        assertThat(newRec.fullName()).isEqualTo("Ana Torres");
        assertThat(staffService.listActiveStaff()).anyMatch(u -> u.username().equals("rec_nuevo"));

        var dailySales = staffService.getReceptionistDailySales(2L, 14);
        assertThat(dailySales.dailySeries()).hasSize(14);
        assertThat(dailySales.totalSalesCount()).isGreaterThanOrEqualTo(1);

        catalogInventoryService.replenishStock(new StockReplenishmentRequest(
                1L, 5, "Proveedor Lima SAC", "FAC-001", new BigDecimal("30.00")), "almacen");
        var warehouseLogs = staffService.listWarehouseActivity("almacen");
        assertThat(warehouseLogs).isNotEmpty();
        assertThat(warehouseLogs.get(0).workerFullName()).contains("Miguel");

        staffService.deleteStaff(newRec.id(), "admin");
        assertThat(staffService.listActiveStaff()).noneMatch(u -> u.username().equals("rec_nuevo"));
    }

    @Test
    void stockSemaphorePolicy_coversAllThresholds() {
        assertThat(StockSemaphorePolicy.evaluate(0, 5, 10)).isEqualTo(StockAlertLevel.CRITICO);
        assertThat(StockSemaphorePolicy.evaluate(3, 5, 10)).isEqualTo(StockAlertLevel.CRITICO);
        assertThat(StockSemaphorePolicy.evaluate(5, 2, 10)).isEqualTo(StockAlertLevel.CRITICO);
        assertThat(StockSemaphorePolicy.evaluate(8, 3, 10)).isEqualTo(StockAlertLevel.ALERTA);
        assertThat(StockSemaphorePolicy.evaluate(6, 4, null)).isEqualTo(StockAlertLevel.ALERTA);
        assertThat(StockSemaphorePolicy.evaluate(25, 4, 10)).isEqualTo(StockAlertLevel.NORMAL);
        assertThat(StockSemaphorePolicy.evaluate(15, 4, null)).isEqualTo(StockAlertLevel.NORMAL);
    }

    @Test
    void authAndWorkshopSettings_coverFallbacksAndRoles() {
        assertThat(AuthService.maxDiscountForRole(Role.ADMIN)).isEqualTo(15);
        assertThat(AuthService.maxDiscountForRole(Role.RECEPCIONISTA)).isEqualTo(5);
        assertThat(AuthService.maxDiscountForRole(Role.ALMACEN)).isZero();

        assertThatThrownBy(() -> authService.refreshSession("nonexistent"))
                .isInstanceOf(BadCredentialsException.class);

        workshopSettingsRepository.deleteAll();
        var fallback = workshopSettingsService.getSettings();
        assertThat(fallback.businessName()).isEqualTo("[Nombre del Taller Automotriz]");

        var recreated = workshopSettingsService.updateSettings(new WorkshopSettingsUpdateRequest(
                "Taller Demo", "Lema Demo", "20123456789", "Calle 1", "999888777", null, null
        ));
        assertThat(recreated.quoteValidityDays()).isEqualTo(7);
    }

    @Test
    void customerAndVehicleValidation_coversAllBranches() {
        assertThat(customerVehicleService.listCustomers(null)).isNotEmpty();
        assertThat(customerVehicleService.listCustomers("Paredes")).isNotEmpty();
        assertThat(customerVehicleService.searchVehiclesForPos(null)).isNotEmpty();

        // Missing Ley 29733 consent
        assertThatThrownBy(() -> customerVehicleService.createCustomer(
                new CustomerRequest(DocumentType.DNI, "12345678", "Test", "999111222", null, null, false)
        )).isInstanceOf(BusinessRuleException.class);

        // Invalid DNI & RUC formats
        assertThatThrownBy(() -> customerVehicleService.createCustomer(
                new CustomerRequest(DocumentType.DNI, "1234", "Test", "999111222", null, null, true)
        )).isInstanceOf(BusinessRuleException.class);

        assertThatThrownBy(() -> customerVehicleService.createCustomer(
                new CustomerRequest(DocumentType.RUC, "30123456789", "Empresa", "999111222", null, null, true)
        )).isInstanceOf(BusinessRuleException.class);

        // Duplicate DNI
        assertThatThrownBy(() -> customerVehicleService.createCustomer(
                new CustomerRequest(DocumentType.DNI, "44821903", "Duplicado", "999111222", null, null, true)
        )).isInstanceOf(DuplicateResourceException.class);

        // Create & update customer
        var created = customerVehicleService.createCustomer(
                new CustomerRequest(DocumentType.DNI, "76543210", "Ana Torres", "988776655", "", "", true)
        );
        var updated = customerVehicleService.updateCustomer(created.id(),
                new CustomerRequest(DocumentType.DNI, "76543211", "Ana Torres M.", "988776655", "ana@test.pe", "Surco", true)
        );
        assertThat(updated.documentNumber()).isEqualTo("76543211");

        assertThatThrownBy(() -> customerVehicleService.updateCustomer(created.id(),
                new CustomerRequest(DocumentType.DNI, "44821903", "Colision", "988776655", null, null, true)
        )).isInstanceOf(DuplicateResourceException.class);

        assertThatThrownBy(() -> customerVehicleService.updateCustomer(9999L,
                new CustomerRequest(DocumentType.DNI, "76543211", "NoExiste", "988776655", null, null, true)
        )).isInstanceOf(ResourceNotFoundException.class);

        // Vehicle validations: invalid plate, special plate, mileage regression & override
        assertThatThrownBy(() -> customerVehicleService.createVehicle(
                new VehicleRequest(created.id(), "INVALIDPLATE", false, null, "Yaris", 2021, "1.5", 10000, false)
        )).isInstanceOf(BusinessRuleException.class);

        assertThatThrownBy(() -> customerVehicleService.createVehicle(
                new VehicleRequest(created.id(), "ABC-123", false, null, "Yaris", 2021, "1.5", 10000, false)
        )).isInstanceOf(DuplicateResourceException.class);

        var specialVeh = customerVehicleService.createVehicle(
                new VehicleRequest(created.id(), "DIPL-01", true, "", "LandCruiser", 2024, "VX", 85000, false)
        );
        assertThat(specialVeh.suggestedPreventiveKit()).isNull();

        assertThatThrownBy(() -> customerVehicleService.updateVehicle(specialVeh.id(),
                new VehicleRequest(created.id(), "DIPL-01", true, "VIN123", "LandCruiser", 2024, "VX", 50000, false)
        )).isInstanceOf(BusinessRuleException.class);

        var overriddenVeh = customerVehicleService.updateVehicle(specialVeh.id(),
                new VehicleRequest(created.id(), "DIPL-02", true, "VIN123", "Yaris", 2024, "1.5", 95000, true)
        );
        assertThat(overriddenVeh.currentMileageKm()).isEqualTo(95000);
        assertThat(overriddenVeh.suggestedPreventiveKit()).isNotNull();
    }

    @Test
    void catalogAndQuoteEdgeCases_coverCRUDAndStateGuards() {
        // Search parts with text query, universal fallback & update part
        assertThat(catalogInventoryService.searchParts("04152", "Todos", null)).isNotEmpty();
        assertThat(catalogInventoryService.searchParts("inexistente-xyz", null, null)).isEmpty();

        var createdPart = catalogInventoryService.createPart(new PartRequest(
                "ALT-FIL-999", "04152-YZZA6", PartBrand.ALTERNATIVO, "Filtro Económico",
                "Filtros", "Universal Toyota", new BigDecimal("25.00"), 12, 3, List.of()
        ));
        assertThatThrownBy(() -> catalogInventoryService.createPart(new PartRequest(
                "ALT-FIL-999", "04152-YZZA6", PartBrand.ALTERNATIVO, "Dup",
                "Filtros", "Universal", new BigDecimal("25.00"), 12, 3, null
        ))).isInstanceOf(DuplicateResourceException.class);

        var updatedPart = catalogInventoryService.updatePart(createdPart.id(), new PartRequest(
                "ALT-FIL-998", "04152-YZZA6", PartBrand.ALTERNATIVO, "Filtro Económico V2",
                "Filtros", "Yaris", new BigDecimal("28.00"), 15, 4,
                List.of(new CompatibilitySpec("Yaris", 2018, 2025, ""))
        ));
        assertThat(updatedPart.sku()).isEqualTo("ALT-FIL-998");

        var createdLabor = catalogInventoryService.createLaborRate(new LaborRateRequest(
                "MO-ALIN-3D", "Alineamiento Computarizado 3D", new BigDecimal("0.75"), null, new BigDecimal("70.00")
        ));
        assertThat(createdLabor.code()).isEqualTo("MO-ALIN-3D");
        assertThatThrownBy(() -> catalogInventoryService.createLaborRate(new LaborRateRequest(
                "MO-ALIN-3D", "Dup", new BigDecimal("0.75"), null, new BigDecimal("70.00")
        ))).isInstanceOf(DuplicateResourceException.class);

        var updatedLabor = catalogInventoryService.updateLaborRate(createdLabor.id(), new LaborRateRequest(
                "MO-ALIN-3D-V2", "Alineamiento 3D Actualizado", new BigDecimal("1.00"), 10000, new BigDecimal("85.00")
        ));
        assertThat(updatedLabor.priceIgv()).isEqualByComparingTo("85.00");
        assertThatThrownBy(() -> catalogInventoryService.updateLaborRate(createdLabor.id(), new LaborRateRequest(
                "MO-MANT-10K", "Dup", new BigDecimal("1.00"), null, new BigDecimal("85.00")
        ))).isInstanceOf(DuplicateResourceException.class);
        assertThatThrownBy(() -> catalogInventoryService.updateLaborRate(9999L, new LaborRateRequest(
                "MO-NO-EXISTE", "X", new BigDecimal("1.00"), null, new BigDecimal("85.00")
        ))).isInstanceOf(ResourceNotFoundException.class);

        // Update part preserving existing compatibilities when compatibilities is null
        var preservedPart = catalogInventoryService.updatePart(updatedPart.id(), new PartRequest(
                "ALT-FIL-998", "04152-YZZA6", PartBrand.ALTERNATIVO, "Filtro Económico V3",
                "Filtros", "Yaris", new BigDecimal("32.00"), 15, 4, null
        ));
        assertThat(preservedPart.salePriceIgv()).isEqualByComparingTo("32.00");

        // Quotes listing, filtering, updating PENDIENTE, rejecting PENDIENTE, and state errors
        assertThat(quoteService.listQuotes(QuoteStatus.PENDIENTE, "Yaris")).isNotEmpty();
        assertThat(quoteService.listQuotes(null, "")).isNotEmpty();

        // Vehicle mismatch with customer
        assertThatThrownBy(() -> quoteService.createQuote(new QuoteUpsertRequest(
                1L, 2L, 60000, BigDecimal.ZERO, null,
                List.of(new QuoteItemRequest(QuoteItemType.LABOR, null, 1L, 1))
        ), "recepcion")).isInstanceOf(BusinessRuleException.class);

        // Missing partId / laborRateId guards
        assertThatThrownBy(() -> quoteService.createQuote(new QuoteUpsertRequest(
                1L, 1L, 40000, BigDecimal.ZERO, null,
                List.of(new QuoteItemRequest(QuoteItemType.PART, null, null, 1))
        ), "recepcion")).isInstanceOf(BusinessRuleException.class);

        assertThatThrownBy(() -> quoteService.createQuote(new QuoteUpsertRequest(
                1L, 1L, 40000, BigDecimal.ZERO, null,
                List.of(new QuoteItemRequest(QuoteItemType.LABOR, null, null, 1))
        ), "recepcion")).isInstanceOf(BusinessRuleException.class);

        // Update PENDIENTE quote #5 and then reject it directly from PENDIENTE
        var updatedQuote = quoteService.updateQuote(5L, new QuoteUpsertRequest(
                2L, 2L, 59500, null, "Actualizado en mostrador",
                List.of(new QuoteItemRequest(QuoteItemType.PART, 13L, null, 1))
        ), "admin");
        assertThat(updatedQuote.mileageAtQuote()).isEqualTo(59500);

        // Substitute without autoApprove
        var subNoApprove = quoteService.substitutePartInQuote(5L,
                new SubstitutePartRequest(13L, 15L, false), "admin");
        assertThat(subNoApprove.status()).isEqualTo(QuoteStatus.PENDIENTE);

        assertThatThrownBy(() -> quoteService.substitutePartInQuote(5L,
                new SubstitutePartRequest(999L, 15L, false), "admin"))
                .isInstanceOf(BusinessRuleException.class);

        byte[] pdfNoDiscount = quotePdfService.generateQuotePdf(5L);
        assertThat(pdfNoDiscount).isNotEmpty();

        // Also cover CERRADA PDF fallback when closedAt is null vs populated (#2 is CERRADA)
        var closedEntity = quoteService.getQuoteEntity(2L);
        closedEntity.setClosedAt(null);
        byte[] pdfClosedFallback = quotePdfService.generateQuotePdf(2L);
        assertThat(pdfClosedFallback).isNotEmpty();

        var rejectedPending = quoteService.rejectQuote(5L,
                new QuoteRejectRequest(RejectionReason.TIEMPO_ESPERA, null), "recepcion");
        assertThat(rejectedPending.status()).isEqualTo(QuoteStatus.RECHAZADA);

        // State transition guards on non-PENDIENTE / CERRADA quotes (#2 is CERRADA)
        assertThatThrownBy(() -> quoteService.updateQuote(2L, new QuoteUpsertRequest(
                5L, 5L, 80000, BigDecimal.ZERO, null,
                List.of(new QuoteItemRequest(QuoteItemType.LABOR, null, 1L, 1))
        ), "admin")).isInstanceOf(BusinessRuleException.class);

        assertThatThrownBy(() -> quoteService.approveQuote(2L, "admin"))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> quoteService.rejectQuote(2L,
                new QuoteRejectRequest(RejectionReason.OTRO, "cerrada"), "admin"))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> quoteService.closeQuote(6L))
                .isInstanceOf(BusinessRuleException.class);

        // Forecast dashboard fallback when no runs exist
        demandForecastRepository.deleteAllInBatch();
        mlModelRunRepository.deleteAllInBatch();
        var dashFallback = forecastDashboardService.getDashboard();
        assertThat(dashFallback.modelHealth().executionSource()).isEqualTo("DEFAULT");
    }
}

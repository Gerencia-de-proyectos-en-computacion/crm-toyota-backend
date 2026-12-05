package com.tricore.crmtoyota.service;

import com.tricore.crmtoyota.domain.entity.*;
import com.tricore.crmtoyota.domain.enums.DocumentType;
import com.tricore.crmtoyota.domain.enums.Role;
import com.tricore.crmtoyota.domain.enums.SubscriptionPlan;
import com.tricore.crmtoyota.domain.enums.TenantStatus;
import com.tricore.crmtoyota.dto.PlatformDtos.*;
import com.tricore.crmtoyota.exception.BusinessRuleException;
import com.tricore.crmtoyota.exception.DuplicateResourceException;
import com.tricore.crmtoyota.exception.ResourceNotFoundException;
import com.tricore.crmtoyota.repository.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;

@Service
public class PlatformTenantService {

    private final TenantRepository tenantRepository;
    private final WorkshopSettingsRepository workshopSettingsRepository;
    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final VehicleRepository vehicleRepository;
    private final QuoteRepository quoteRepository;
    private final PasswordEncoder passwordEncoder;

    public PlatformTenantService(
            TenantRepository tenantRepository,
            WorkshopSettingsRepository workshopSettingsRepository,
            UserRepository userRepository,
            CustomerRepository customerRepository,
            VehicleRepository vehicleRepository,
            QuoteRepository quoteRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.tenantRepository = tenantRepository;
        this.workshopSettingsRepository = workshopSettingsRepository;
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.vehicleRepository = vehicleRepository;
        this.quoteRepository = quoteRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public PlatformDashboardResponse getDashboard() {
        List<Tenant> all = tenantRepository.findAllByOrderByIdDesc();
        long activeCount = all.stream().filter(t -> t.getStatus() == TenantStatus.ACTIVO).count();
        long suspendedCount = all.stream().filter(t -> t.getStatus() == TenantStatus.SUSPENDIDO).count();
        long proCount = all.stream().filter(t -> t.getSubscriptionPlan() == SubscriptionPlan.PRO).count();
        long basicCount = all.stream().filter(t -> t.getSubscriptionPlan() == SubscriptionPlan.BASICO).count();
        List<TenantSummaryResponse> summaries = all.stream().map(this::toSummary).toList();
        return new PlatformDashboardResponse(activeCount, proCount, basicCount, suspendedCount, summaries);
    }

    @Transactional
    public TenantSummaryResponse createTenant(CreateTenantRequest req) {
        String ruc = req.ruc().trim();
        if (tenantRepository.existsByRuc(ruc)) {
            throw new DuplicateResourceException("Ya existe un taller registrado con el RUC " + ruc);
        }
        String cleanUsername = req.adminUsername().trim().replaceAll("^@", "").toLowerCase(Locale.ROOT);
        if (cleanUsername.contains(" ") || cleanUsername.length() < 3) {
            throw new BusinessRuleException("El usuario del administrador debe tener al menos 3 caracteres sin espacios.");
        }
        if (userRepository.existsByUsernameIgnoreCase(cleanUsername)) {
            throw new DuplicateResourceException("El usuario '@" + cleanUsername + "' ya está en uso.");
        }

        OffsetDateTime now = OffsetDateTime.now();
        String code = generateUniqueCode(req.businessName());

        Tenant tenant = new Tenant();
        tenant.setCode(code);
        tenant.setBusinessName(req.businessName().trim());
        tenant.setRuc(ruc);
        tenant.setAddress(req.address().trim());
        tenant.setPhone(req.phone().trim());
        tenant.setEmail(req.email() != null && !req.email().isBlank() ? req.email().trim() : null);
        tenant.setSubscriptionPlan(req.subscriptionPlan());
        tenant.setStatus(TenantStatus.ACTIVO);
        tenant.setCreatedAt(now);
        tenant.setUpdatedAt(now);
        Tenant savedTenant = tenantRepository.saveAndFlush(tenant);

        WorkshopSettings ws = new WorkshopSettings();
        ws.setId(savedTenant.getId());
        ws.setTenantId(savedTenant.getId());
        ws.setBusinessName(savedTenant.getBusinessName());
        ws.setSlogan("Servicio Técnico y Repuestos Especializados Toyota");
        ws.setRuc(savedTenant.getRuc());
        ws.setAddress(savedTenant.getAddress());
        ws.setPhone(savedTenant.getPhone());
        ws.setEmail(savedTenant.getEmail());
        ws.setCurrencySymbol("S/");
        ws.setQuoteValidityDays(7);
        ws.setUpdatedAt(now);
        workshopSettingsRepository.save(ws);

        User admin = new User();
        admin.setTenantId(savedTenant.getId());
        admin.setUsername(cleanUsername);
        admin.setPasswordHash(passwordEncoder.encode(req.adminPassword()));
        admin.setFullName(CustomerNameFormat.normalize(req.adminFullName(), false));
        admin.setStationLabel(
                req.adminStationLabel() != null && !req.adminStationLabel().isBlank()
                        ? req.adminStationLabel().trim()
                        : "Dirección General"
        );
        admin.setRole(Role.ADMIN);
        admin.setActive(true);
        admin.setCreatedAt(now);
        userRepository.save(admin);

        // Cliente y vehículo anónimo propio de este taller
        Customer anonCust = new Customer();
        anonCust.setTenantId(savedTenant.getId());
        anonCust.setDocumentType(DocumentType.DNI);
        anonCust.setDocumentNumber(String.format("0000%04d", savedTenant.getId()));
        anonCust.setFullName("Cliente Anónimo / Mostrador");
        anonCust.setPhone("000000000");
        anonCust.setDataConsentAccepted(true);
        anonCust.setDataConsentAt(now);
        anonCust.setConsentVersion("VENTA_ANONIMA_MOSTRADOR");
        anonCust.setCreatedAt(now);
        Customer savedAnon = customerRepository.save(anonCust);

        Vehicle anonVeh = new Vehicle();
        anonVeh.setTenantId(savedTenant.getId());
        anonVeh.setCustomer(savedAnon);
        anonVeh.setLicensePlate(String.format("ANON-%03d", savedTenant.getId()));
        anonVeh.setSpecialPlate(true);
        anonVeh.setModel("Varios");
        anonVeh.setManufactureYear(2026);
        anonVeh.setTrimVersion("Mostrador");
        anonVeh.setCurrentMileageKm(0);
        anonVeh.setCreatedAt(now);
        vehicleRepository.save(anonVeh);

        return toSummary(savedTenant);
    }

    @Transactional
    public TenantSummaryResponse updateTenant(Long id, UpdateTenantRequest req) {
        Tenant tenant = tenantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Taller no encontrado: " + id));
        String ruc = req.ruc().trim();
        if (tenantRepository.existsByRucAndIdNot(ruc, id)) {
            throw new DuplicateResourceException("Ya existe otro taller con el RUC " + ruc);
        }

        OffsetDateTime now = OffsetDateTime.now();
        tenant.setBusinessName(req.businessName().trim());
        tenant.setRuc(ruc);
        tenant.setAddress(req.address().trim());
        tenant.setPhone(req.phone().trim());
        tenant.setEmail(req.email() != null && !req.email().isBlank() ? req.email().trim() : null);
        tenant.setSubscriptionPlan(req.subscriptionPlan());
        tenant.setUpdatedAt(now);
        Tenant saved = tenantRepository.save(tenant);

        workshopSettingsRepository.findByTenantId(id).ifPresent(ws -> {
            ws.setBusinessName(saved.getBusinessName());
            ws.setRuc(saved.getRuc());
            ws.setAddress(saved.getAddress());
            ws.setPhone(saved.getPhone());
            ws.setEmail(saved.getEmail());
            ws.setUpdatedAt(now);
            workshopSettingsRepository.save(ws);
        });

        return toSummary(saved);
    }

    @Transactional
    public TenantSummaryResponse updateTenantStatus(Long id, UpdateTenantStatusRequest req) {
        Tenant tenant = tenantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Taller no encontrado: " + id));
        tenant.setStatus(req.status());
        tenant.setUpdatedAt(OffsetDateTime.now());
        return toSummary(tenantRepository.save(tenant));
    }

    @Transactional
    public void resetAdminPassword(Long id, ResetAdminPasswordRequest req) {
        if (!tenantRepository.existsById(id)) {
            throw new ResourceNotFoundException("Taller no encontrado: " + id);
        }
        User admin = userRepository.findFirstByTenantIdAndRoleOrderByIdAsc(id, Role.ADMIN)
                .orElseThrow(() -> new ResourceNotFoundException("Cuenta administradora no encontrada para el taller " + id));
        admin.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        userRepository.save(admin);
    }

    private TenantSummaryResponse toSummary(Tenant t) {
        User admin = userRepository.findFirstByTenantIdAndRoleOrderByIdAsc(t.getId(), Role.ADMIN).orElse(null);
        long userCount = userRepository.countByTenantIdAndActiveTrue(t.getId());
        long quoteCount = quoteRepository.countByTenantId(t.getId());
        return new TenantSummaryResponse(
                t.getId(),
                t.getCode(),
                t.getBusinessName(),
                t.getRuc(),
                t.getAddress(),
                t.getPhone(),
                t.getEmail(),
                t.getSubscriptionPlan(),
                t.getStatus(),
                admin != null ? admin.getFullName().trim() : "Sin administrador",
                admin != null ? admin.getUsername() : "—",
                userCount,
                quoteCount,
                t.getCreatedAt()
        );
    }

    private String generateUniqueCode(String businessName) {
        String normalized = Normalizer.normalize(businessName, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
        if (normalized.isBlank()) {
            normalized = "taller";
        }
        if (normalized.length() > 30) {
            normalized = normalized.substring(0, 30);
        }
        String candidate = normalized;
        int suffix = 2;
        while (tenantRepository.existsByCodeIgnoreCase(candidate)) {
            candidate = normalized + "-" + suffix++;
        }
        return candidate;
    }
}

package com.tricore.crmtoyota.service;

import com.tricore.crmtoyota.domain.entity.Tenant;
import com.tricore.crmtoyota.domain.entity.WorkshopSettings;
import com.tricore.crmtoyota.dto.WorkshopSettingsDtos.WorkshopSettingsResponse;
import com.tricore.crmtoyota.dto.WorkshopSettingsDtos.WorkshopSettingsUpdateRequest;
import com.tricore.crmtoyota.repository.TenantRepository;
import com.tricore.crmtoyota.repository.WorkshopSettingsRepository;
import com.tricore.crmtoyota.security.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

@Service
public class WorkshopSettingsService {

    private static final Long DEFAULT_TENANT_ID = 1L;
    private static final String DEFAULT_PLACEHOLDER = "[Nombre del Taller Automotriz]";

    private final WorkshopSettingsRepository repository;
    private final TenantRepository tenantRepository;

    public WorkshopSettingsService(WorkshopSettingsRepository repository, TenantRepository tenantRepository) {
        this.repository = repository;
        this.tenantRepository = tenantRepository;
    }

    @Transactional(readOnly = true)
    public WorkshopSettings getEntity() {
        Long tenantId = TenantContext.getTenantId() != null ? TenantContext.getTenantId() : DEFAULT_TENANT_ID;
        Tenant tenant = tenantRepository.findById(tenantId).orElse(null);
        return repository.findByTenantId(tenantId)
                .map(ws -> {
                    if (tenant != null && (ws.getBusinessName() == null || ws.getBusinessName().isBlank()
                            || DEFAULT_PLACEHOLDER.equals(ws.getBusinessName()))) {
                        ws.setBusinessName(tenant.getBusinessName());
                    }
                    return ws;
                })
                .orElseGet(() -> {
                    WorkshopSettings fallback = new WorkshopSettings();
                    fallback.setId(tenantId);
                    fallback.setTenantId(tenantId);
                    fallback.setBusinessName(tenant != null ? tenant.getBusinessName() : DEFAULT_PLACEHOLDER);
                    fallback.setSlogan("Servicio Técnico y Repuestos Especializados Toyota");
                    fallback.setRuc(tenant != null ? tenant.getRuc() : "20000000001");
                    fallback.setAddress(tenant != null ? tenant.getAddress() : "Av. Principal 100, Lima, Perú");
                    fallback.setPhone(tenant != null ? tenant.getPhone() : "+51 999 888 777");
                    fallback.setEmail(tenant != null && tenant.getEmail() != null
                            ? tenant.getEmail()
                            : "mostrador@tallertecnicotoyota.pe");
                    fallback.setCurrencySymbol("S/");
                    fallback.setQuoteValidityDays(7);
                    fallback.setUpdatedAt(OffsetDateTime.now());
                    return fallback;
                });
    }

    @Transactional(readOnly = true)
    public WorkshopSettingsResponse getSettings() {
        return toResponse(getEntity());
    }

    @Transactional
    public WorkshopSettingsResponse updateSettings(WorkshopSettingsUpdateRequest req) {
        Long tenantId = TenantContext.resolveTenantId();
        OffsetDateTime now = OffsetDateTime.now();
        WorkshopSettings entity = repository.findByTenantId(tenantId).orElseGet(() -> {
            WorkshopSettings ws = new WorkshopSettings();
            ws.setId(tenantId);
            ws.setTenantId(tenantId);
            ws.setCurrencySymbol("S/");
            return ws;
        });
        entity.setBusinessName(req.businessName().trim());
        entity.setSlogan(req.slogan().trim());
        entity.setRuc(req.ruc().trim());
        entity.setAddress(req.address().trim());
        entity.setPhone(req.phone().trim());
        entity.setEmail(req.email() != null ? req.email().trim() : null);
        entity.setQuoteValidityDays(req.quoteValidityDays() != null ? req.quoteValidityDays() : 7);
        entity.setUpdatedAt(now);
        WorkshopSettings saved = repository.save(entity);

        tenantRepository.findById(tenantId).ifPresent(t -> {
            t.setBusinessName(saved.getBusinessName());
            t.setRuc(saved.getRuc());
            t.setAddress(saved.getAddress());
            t.setPhone(saved.getPhone());
            t.setEmail(saved.getEmail());
            t.setUpdatedAt(now);
            tenantRepository.save(t);
        });

        return toResponse(saved);
    }

    private WorkshopSettingsResponse toResponse(WorkshopSettings s) {
        return new WorkshopSettingsResponse(
                s.getBusinessName(),
                s.getSlogan(),
                s.getRuc(),
                s.getAddress(),
                s.getPhone(),
                s.getEmail(),
                s.getCurrencySymbol(),
                s.getQuoteValidityDays(),
                s.getUpdatedAt()
        );
    }
}

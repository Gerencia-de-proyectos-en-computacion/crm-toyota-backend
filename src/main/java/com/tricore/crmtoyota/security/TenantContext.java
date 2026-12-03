package com.tricore.crmtoyota.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class TenantContext {

    private static final ThreadLocal<Long> CURRENT_TENANT = new ThreadLocal<>();

    private TenantContext() {}

    public static void setTenantId(Long tenantId) {
        CURRENT_TENANT.set(tenantId);
    }

    public static Long getTenantId() {
        return CURRENT_TENANT.get();
    }

    public static Long resolveTenantId() {
        Long tenantId = CURRENT_TENANT.get();
        if (tenantId != null) {
            return tenantId;
        }
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated()) {
            throw new AccessDeniedException("La operación requiere un taller (tenant) activo.");
        }
        return 1L;
    }

    public static void clear() {
        CURRENT_TENANT.remove();
    }
}

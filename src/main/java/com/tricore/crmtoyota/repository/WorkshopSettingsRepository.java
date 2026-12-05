package com.tricore.crmtoyota.repository;

import com.tricore.crmtoyota.domain.entity.WorkshopSettings;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface WorkshopSettingsRepository extends JpaRepository<WorkshopSettings, Long> {
    Optional<WorkshopSettings> findByTenantId(Long tenantId);
}

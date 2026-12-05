package com.tricore.crmtoyota.repository;

import com.tricore.crmtoyota.domain.entity.InventoryMovement;
import com.tricore.crmtoyota.domain.enums.MovementType;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface InventoryMovementRepository extends JpaRepository<InventoryMovement, Long> {
    List<InventoryMovement> findTop50ByOrderByCreatedAtDesc();
    List<InventoryMovement> findTop50ByTenantIdOrderByCreatedAtDesc(Long tenantId);
    List<InventoryMovement> findByTenantId(Long tenantId);
    List<InventoryMovement> findTop100ByTenantIdAndMovementTypeOrderByCreatedAtDesc(Long tenantId, MovementType movementType);
    List<InventoryMovement> findTop100ByTenantIdAndMovementTypeAndPerformedByIgnoreCaseOrderByCreatedAtDesc(
            Long tenantId,
            MovementType movementType,
            String performedBy
    );
    long countByTenantIdAndMovementTypeAndPerformedByIgnoreCase(Long tenantId, MovementType movementType, String performedBy);
}

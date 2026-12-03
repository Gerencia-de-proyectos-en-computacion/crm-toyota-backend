package com.tricore.crmtoyota.repository;

import com.tricore.crmtoyota.domain.entity.InventoryMovement;
import com.tricore.crmtoyota.domain.enums.MovementType;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface InventoryMovementRepository extends JpaRepository<InventoryMovement, Long> {
    List<InventoryMovement> findTop50ByOrderByCreatedAtDesc();
    List<InventoryMovement> findTop100ByMovementTypeOrderByCreatedAtDesc(MovementType movementType);
    List<InventoryMovement> findTop100ByMovementTypeAndPerformedByIgnoreCaseOrderByCreatedAtDesc(
            MovementType movementType,
            String performedBy
    );
    long countByMovementTypeAndPerformedByIgnoreCase(MovementType movementType, String performedBy);
}

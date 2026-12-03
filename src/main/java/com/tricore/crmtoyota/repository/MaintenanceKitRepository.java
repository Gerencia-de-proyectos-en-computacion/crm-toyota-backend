package com.tricore.crmtoyota.repository;

import com.tricore.crmtoyota.domain.entity.MaintenanceKit;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;
import java.util.List;
import java.util.Set;

public interface MaintenanceKitRepository extends JpaRepository<MaintenanceKit, Long> {
    @EntityGraph(attributePaths = {"laborRate", "items", "items.part", "items.part.automaticLaborRate"})
    List<MaintenanceKit> findByModelIgnoreCaseAndActiveTrueOrderByIntervalKmAsc(String model);

    @EntityGraph(attributePaths = {"laborRate", "items", "items.part", "items.part.automaticLaborRate"})
    List<MaintenanceKit> findByActiveTrueOrderByModelAscIntervalKmAsc();

    @Query("""
            SELECT DISTINCT UPPER(p.oemReferenceCode)
            FROM MaintenanceKit k
            JOIN k.items ki
            JOIN ki.part p
            WHERE k.active = true
              AND UPPER(k.model) = UPPER(:model)
              AND k.laborRate.id IN :laborRateIds
            """)
    Set<String> findCoveredOemCodesByModelAndLaborRateIds(
            @Param("model") String model,
            @Param("laborRateIds") Collection<Long> laborRateIds
    );
}

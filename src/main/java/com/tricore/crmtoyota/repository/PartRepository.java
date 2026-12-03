package com.tricore.crmtoyota.repository;

import com.tricore.crmtoyota.domain.entity.Part;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PartRepository extends JpaRepository<Part, Long> {
    Optional<Part> findBySkuIgnoreCase(String sku);
    boolean existsBySkuIgnoreCase(String sku);
    List<Part> findByActiveTrueOrderByCategoryAscNameAsc();

    @EntityGraph(attributePaths = {"automaticLaborRate", "compatibilities"})
    @Query("SELECT DISTINCT p FROM Part p WHERE p.active = true ORDER BY p.category ASC, p.name ASC")
    List<Part> findActiveCatalogWithDetails();

    @EntityGraph(attributePaths = {"automaticLaborRate"})
    @Query("SELECT p FROM Part p WHERE p.id IN :ids")
    List<Part> findAllByIdWithAutomaticLabor(@Param("ids") Collection<Long> ids);

    List<Part> findByOemReferenceCodeIgnoreCaseAndIdNotAndActiveTrueAndCurrentStockGreaterThanOrderBySalePriceIgvAsc(
            String oemReferenceCode, Long excludedPartId, int minStockExclusive);
}

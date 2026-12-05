package com.tricore.crmtoyota.repository;

import com.tricore.crmtoyota.domain.entity.Tenant;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TenantRepository extends JpaRepository<Tenant, Long> {
    boolean existsByRuc(String ruc);
    boolean existsByRucAndIdNot(String ruc, Long id);
    boolean existsByCodeIgnoreCase(String code);
    List<Tenant> findAllByOrderByIdDesc();
}

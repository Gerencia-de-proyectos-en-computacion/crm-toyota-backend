package com.tricore.crmtoyota.repository;

import com.tricore.crmtoyota.domain.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Long> {
    Optional<Customer> findByDocumentNumber(String documentNumber);
    boolean existsByDocumentNumber(String documentNumber);
    boolean existsByTenantIdAndDocumentNumber(Long tenantId, String documentNumber);
    List<Customer> findByTenantIdOrderByIdDesc(Long tenantId);

    @Query("SELECT c FROM Customer c WHERE c.tenantId = :tenantId AND (LOWER(c.documentNumber) LIKE LOWER(CONCAT('%', :q, '%')) OR LOWER(c.fullName) LIKE LOWER(CONCAT('%', :q, '%'))) ORDER BY c.id DESC")
    List<Customer> searchByTenant(@Param("tenantId") Long tenantId, @Param("q") String query);
}

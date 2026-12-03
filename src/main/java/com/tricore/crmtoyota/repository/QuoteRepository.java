package com.tricore.crmtoyota.repository;

import com.tricore.crmtoyota.domain.entity.Quote;
import com.tricore.crmtoyota.domain.enums.QuoteStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface QuoteRepository extends JpaRepository<Quote, Long> {
    Optional<Quote> findByQuoteNumberIgnoreCase(String quoteNumber);

    @EntityGraph(attributePaths = {"customer", "vehicle", "createdBy", "items", "items.part", "items.part.automaticLaborRate", "items.laborRate"})
    List<Quote> findAllByOrderByIdDesc();

    @EntityGraph(attributePaths = {"customer", "vehicle", "createdBy", "items", "items.part", "items.part.automaticLaborRate", "items.laborRate"})
    List<Quote> findByTenantIdOrderByIdDesc(Long tenantId);

    @EntityGraph(attributePaths = {"customer", "vehicle", "createdBy", "items", "items.part", "items.part.automaticLaborRate", "items.laborRate"})
    List<Quote> findByTenantIdAndStatusOrderByIdDesc(Long tenantId, QuoteStatus status);

    @EntityGraph(attributePaths = {"customer", "vehicle", "createdBy", "items", "items.part", "items.part.automaticLaborRate", "items.laborRate"})
    List<Quote> findByStatusOrderByIdDesc(QuoteStatus status);

    @Override
    @EntityGraph(attributePaths = {"customer", "vehicle", "createdBy", "items", "items.part", "items.part.automaticLaborRate", "items.laborRate"})
    Optional<Quote> findById(Long id);

    @Query(value = "SELECT nextval('quote_number_seq')", nativeQuery = true)
    Long nextQuoteSequence();

    long countByCreatedById(Long userId);
    long countByTenantId(Long tenantId);
    List<Quote> findByCreatedByIdOrderByCreatedAtDesc(Long userId);
    List<Quote> findByTenantIdAndCreatedByIdOrderByCreatedAtDesc(Long tenantId, Long userId);
}

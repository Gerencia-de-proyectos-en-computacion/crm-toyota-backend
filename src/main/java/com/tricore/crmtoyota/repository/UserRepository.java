package com.tricore.crmtoyota.repository;

import com.tricore.crmtoyota.domain.entity.User;
import com.tricore.crmtoyota.domain.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsernameIgnoreCase(String username);
    boolean existsByUsernameIgnoreCase(String username);
    List<User> findByActiveTrueOrderByRoleAscFullNameAsc();
    List<User> findByTenantIdAndActiveTrueOrderByRoleAscFullNameAsc(Long tenantId);
    List<User> findByTenantId(Long tenantId);
    Optional<User> findFirstByTenantIdAndRoleOrderByIdAsc(Long tenantId, Role role);
    long countByTenantIdAndActiveTrue(Long tenantId);
}

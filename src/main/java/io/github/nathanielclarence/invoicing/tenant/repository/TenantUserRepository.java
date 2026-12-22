package io.github.nathanielclarence.invoicing.tenant.repository;

import io.github.nathanielclarence.invoicing.tenant.persistence.TenantUser;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface TenantUserRepository extends Repository<TenantUser, UUID> {

    TenantUser saveAndFlush(TenantUser user);

    Optional<TenantUser> findByUsername(String username);

    boolean existsByUsername(String username);
}

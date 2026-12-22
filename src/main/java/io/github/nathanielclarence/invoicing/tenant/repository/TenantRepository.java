package io.github.nathanielclarence.invoicing.tenant.repository;

import io.github.nathanielclarence.invoicing.tenant.persistence.Tenant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface TenantRepository extends Repository<Tenant, UUID> {

    Tenant save(Tenant tenant);

    Optional<Tenant> findById(UUID id);

    boolean existsById(UUID id);
}

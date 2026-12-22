package io.github.nathanielclarence.invoicing.customer.repository;

import io.github.nathanielclarence.invoicing.customer.persistence.Customer;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

/**
 * Only tenant-scoped queries. Extends the plain {@link Repository} so there is no unscoped
 * {@code findById} or {@code findAll} to call by mistake.
 */
public interface CustomerRepository extends Repository<Customer, UUID> {

    Customer save(Customer customer);

    Optional<Customer> findByTenantIdAndId(UUID tenantId, UUID id);

    List<Customer> findAllByTenantIdOrderByNameAscIdAsc(UUID tenantId);
}

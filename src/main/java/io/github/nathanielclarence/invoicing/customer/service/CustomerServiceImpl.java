package io.github.nathanielclarence.invoicing.customer.service;

import io.github.nathanielclarence.invoicing.customer.CustomerService;
import io.github.nathanielclarence.invoicing.customer.dto.CustomerDetails;
import io.github.nathanielclarence.invoicing.customer.dto.CustomerId;
import io.github.nathanielclarence.invoicing.customer.dto.CustomerUpdate;
import io.github.nathanielclarence.invoicing.customer.dto.NewCustomer;
import io.github.nathanielclarence.invoicing.customer.persistence.Customer;
import io.github.nathanielclarence.invoicing.customer.repository.CustomerRepository;
import io.github.nathanielclarence.invoicing.base.exceptions.CustomerNotFoundException;
import io.github.nathanielclarence.invoicing.tenant.TenantService;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customers;
    private final TenantService tenants;
    private final Clock clock = Clock.systemUTC();

    CustomerServiceImpl(CustomerRepository customers, TenantService tenants) {
        this.customers = customers;
        this.tenants = tenants;
    }

    @Override
    @Transactional
    public CustomerDetails create(NewCustomer customer) {
        var created = new Customer(currentTenantId(), customer.name(), customer.email(), customer.billingAddress(),
                clock.instant());
        return customers.save(created).toDetails();
    }

    @Override
    @Transactional
    public CustomerDetails update(CustomerId id, CustomerUpdate update) {
        var customer = find(id);
        customer.update(update.name(), update.email(), update.billingAddress(), clock.instant());
        return customer.toDetails();
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerDetails get(CustomerId id) {
        return find(id).toDetails();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CustomerDetails> list() {
        return customers.findAllByTenantIdOrderByNameAscIdAsc(currentTenantId()).stream()
                .map(Customer::toDetails)
                .toList();
    }

    private Customer find(CustomerId id) {
        return customers.findByTenantIdAndId(currentTenantId(), id.value())
                .orElseThrow(() -> new CustomerNotFoundException(id.value()));
    }

    private UUID currentTenantId() {
        return tenants.currentTenant().id().value();
    }
}

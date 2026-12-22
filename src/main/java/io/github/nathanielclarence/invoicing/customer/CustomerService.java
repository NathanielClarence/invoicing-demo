package io.github.nathanielclarence.invoicing.customer;

import io.github.nathanielclarence.invoicing.customer.dto.CustomerDetails;
import io.github.nathanielclarence.invoicing.customer.dto.CustomerId;
import io.github.nathanielclarence.invoicing.customer.dto.CustomerUpdate;
import io.github.nathanielclarence.invoicing.customer.dto.NewCustomer;
import io.github.nathanielclarence.invoicing.base.exceptions.CustomerNotFoundException;
import java.util.List;

/** Customers of the signed-in user's tenant. */
public interface CustomerService {

    CustomerDetails create(NewCustomer customer);

    /** @throws CustomerNotFoundException if the customer isn't in the current tenant */
    CustomerDetails update(CustomerId id, CustomerUpdate update);

    /** @throws CustomerNotFoundException if the customer isn't in the current tenant */
    CustomerDetails get(CustomerId id);

    List<CustomerDetails> list();
}

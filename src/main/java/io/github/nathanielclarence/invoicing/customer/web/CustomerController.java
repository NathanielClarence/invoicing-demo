package io.github.nathanielclarence.invoicing.customer.web;

import io.github.nathanielclarence.invoicing.customer.CustomerService;
import io.github.nathanielclarence.invoicing.customer.dto.CustomerDetails;
import io.github.nathanielclarence.invoicing.customer.dto.CustomerId;
import io.github.nathanielclarence.invoicing.customer.dto.CustomerUpdate;
import io.github.nathanielclarence.invoicing.customer.dto.NewCustomer;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/customers")
class CustomerController {

    private final CustomerService customers;

    CustomerController(CustomerService customers) {
        this.customers = customers;
    }

    @GetMapping
    List<CustomerDetails> list() {
        return customers.list();
    }

    @GetMapping("/{id}")
    CustomerDetails get(@PathVariable UUID id) {
        return customers.get(new CustomerId(id));
    }

    @PostMapping
    ResponseEntity<CustomerDetails> create(@Valid @RequestBody NewCustomer customer) {
        var created = customers.create(customer);
        var location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    CustomerDetails update(@PathVariable UUID id, @Valid @RequestBody CustomerUpdate update) {
        return customers.update(new CustomerId(id), update);
    }
}

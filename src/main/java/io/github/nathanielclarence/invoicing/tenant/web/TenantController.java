package io.github.nathanielclarence.invoicing.tenant.web;

import io.github.nathanielclarence.invoicing.tenant.TenantService;
import io.github.nathanielclarence.invoicing.tenant.dto.TenantDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tenant")
class TenantController {

    private final TenantService tenants;

    TenantController(TenantService tenants) {
        this.tenants = tenants;
    }

    @GetMapping
    TenantDetails currentTenant() {
        return tenants.currentTenant();
    }
}

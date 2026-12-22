package io.github.nathanielclarence.invoicing.invoice.service;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class InvoiceConfiguration {

    /** Decides "today" for due dates and paid dates. */
    @Bean
    Clock invoiceClock() {
        return Clock.systemDefaultZone();
    }
}

/**
 * The append-only audit trail of invoice changes, built by listening to invoice events.
 *
 * <p>Other modules use {@link io.github.nathanielclarence.invoicing.audit.AuditService} and the {@code dto} package. The
 * {@code web}, {@code service}, {@code persistence} and {@code repository} packages are internal.
 */
package io.github.nathanielclarence.invoicing.audit;

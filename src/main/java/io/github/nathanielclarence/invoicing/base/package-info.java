/**
 * Shared, technical code that every module may use directly: the exception types and the single
 * handler that turns them into Problem Details.
 *
 * <p>An open module, so every package in it is usable from other modules, and a shared module
 * (see {@link io.github.nathanielclarence.invoicing.InvoicingApplication}), so it is loaded in every module test. It must not depend
 * on any business module, and it holds nothing with business meaning.
 */
@ApplicationModule(type = ApplicationModule.Type.OPEN)
package io.github.nathanielclarence.invoicing.base;

import org.springframework.modulith.ApplicationModule;

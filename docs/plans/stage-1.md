# Stage 1 plan: modules and tests

Status: approved 19 December 2026 and implemented. This copy is updated to match the code; [changes made after approval](#changes-after-approval) are listed at the end. Implements [the design](../design.md).

## Project layout

Base package `io.github.nathanielclarence.invoicing`, Gradle group `io.github.nathanielclarence`.

```text
build.gradle.kts, settings.gradle.kts, gradle/ (wrapper)
docker/
  docker-compose.yaml       PostgreSQL 19, started by `./gradlew bootRun`
  docker-compose.alt.yaml   the app in Docker as well: `docker compose -f docker-compose.alt.yaml up`
  Dockerfile                multi-stage build: JDK 25 builds the jar, JRE 25 runs it
  Dockerfile.dockerignore
.github/workflows/ci.yml
src/main/java/io/github/nathanielclarence/invoicing/
  InvoicingApplication.java
  base/                     shared exceptions and the Problem Details handler
  tenant/  customer/  invoice/  audit/
src/main/resources/
  application.yaml
  db/migration/             Flyway migrations, one history, files named by module
  db/demo/                  demo tenants, users and customers, only on the `demo` profile
src/test/java/...           tests mirror the module packages
```

Build: the Spring Boot 4.2.1 Gradle plugin and the `io.spring.dependency-management` plugin, which imports the Spring Modulith 2.2.0 BOM. The Java toolchain is 25. Dependencies:

- `spring-boot-starter-webmvc`, `-data-jpa`, `-security`, `-validation`, `-flyway`, `flyway-database-postgresql`, `postgresql`
- `spring-modulith-starter-core`, `spring-modulith-starter-jpa`
- `spring-boot-docker-compose` (development only)
- Tests: `spring-boot-starter-test`, `spring-boot-starter-webmvc-test`, `spring-boot-resttestclient`, `spring-boot-testcontainers`, `spring-security-test`, `spring-modulith-starter-test`, `testcontainers-junit-jupiter`, `testcontainers-postgresql`

Hibernate runs with `ddl-auto: validate`, so the entity mappings are checked against the Flyway schema on every test run.

## Modules

### Layout of a business module

`tenant`, `customer`, `invoice` and `audit` share one layout:

```text
invoice/
  InvoiceService.java   the service interface, the module's entry point
  package-info.java
  dto/                  records, typed IDs, enums and events; published with @NamedInterface("dto")
  web/                  controllers
  service/              the service implementation, listeners, service-layer configuration
  persistence/          JPA entities
  repository/           Spring Data repositories and other data access
```

Other modules may use the service interface and `dto`. `web`, `service`, `persistence` and `repository` are internal to the module. Their classes are `public` in Java, because the sub-packages use each other, so `ModularityTests` is what stops other modules from reaching them.

### `base`

An open module (`@ApplicationModule(type = OPEN)`) that every module may use directly, and a shared module (`@Modulithic(sharedModules = "base")`) that is loaded in every module test. It depends on no business module.

- `base/exceptions`:
  - `NotFoundException` (404): `CustomerNotFoundException`, `InvoiceNotFoundException`
  - `ConflictException` (409): `InvoiceStateException`, `InvoiceVersionConflictException`, `UsernameTakenException`
  - The exceptions take plain UUIDs rather than typed IDs. Typed IDs live in the business modules, and using them here would make `base` depend on those modules, which then depend on `base`.
- `base/web/ApiExceptionHandler`: one `@RestControllerAdvice` that turns `NotFoundException` and `ConflictException` into Problem Details. Spring Boot's own Problem Details support (`spring.mvc.problemdetails.enabled`) handles validation errors.

### `tenant`

- `TenantService`: `createTenant(NewTenant)`, `addUser(TenantId, NewUser)`, `currentTenant()` and `currentUser()`
- `dto`: `TenantId`, `TenantDetails`, `CurrentUser(userId, username, tenantId)`, `NewTenant`, `NewUser`
- `web`:
  - `TenantController`: `GET /api/tenant`
  - `SecurityConfiguration`: HTTP Basic, stateless, BCrypt
- `service`:
  - `TenantServiceImpl`: `currentTenant()` reads the signed-in principal and fails if there is none
  - `TenantUserDetailsService`
  - `TenantUserPrincipal`, which carries the user's tenant
- `persistence`: `Tenant`, `TenantUser`
- `repository`: `TenantRepository`, `TenantUserRepository`
- Tables:
  - `tenant`, with its currency
  - `tenant_user`, with usernames unique across all tenants because the username is the login

### `customer`

- `CustomerService`: `create`, `update`, `get(CustomerId)` and `list()`, always in the current tenant
- `dto`: `CustomerId`, `CustomerDetails`, `NewCustomer`, `CustomerUpdate`
- `web`: `CustomerController`: `GET, POST /api/customers` and `GET, PUT /api/customers/{id}`
- `service`: `CustomerServiceImpl`
- `persistence`: `Customer`
- `repository`: `CustomerRepository`, which extends `Repository<Customer, UUID>` with tenant-scoped methods only
- Table: `customer` (`tenant_id`, `id`, name, email, billing address), with a unique key on `(tenant_id, id)` so that other tables can reference it

### `invoice`

- `InvoiceService`: `createDraft`, `updateDraft`, `deleteDraft`, `get`, `list`, `send`, `markOverdue` and `markPaid`
- `dto`:
  - records: `InvoiceId`, `InvoiceDetails`, `LineItemDetails`, `NewInvoice`, `NewLineItem`, `InvoiceUpdate` (which carries the expected version), `InvoiceStatus`, `InvoiceChange`
  - events: the sealed `InvoiceEvent`, which `InvoiceCreated`, `InvoiceUpdated`, `InvoiceStatusChanged` and `InvoiceDeleted` implement. Each carries an event id, tenant, invoice, invoice number, acting user, time, and what changed.
- `web`: `InvoiceController`:
  - `GET, POST /api/invoices`
  - `GET, PUT, DELETE /api/invoices/{id}`
  - `POST /api/invoices/{id}/send`, `/mark-overdue` and `/mark-paid`
- `service`:
  - `InvoiceServiceImpl`: calls `CustomerService.get` to check the customer, and `TenantService` for the tenant and user. It publishes the events.
  - `InvoiceConfiguration`: the `Clock` that decides "today"
- `persistence`:
  - `Invoice`, the aggregate. Totals, rounding and the status rules live here. Its version is a nullable `Long`, so Spring Data inserts new invoices rather than merging them.
  - `LineItem`: keeps quantities to 3 decimal places and prices to 2, the same as the database columns
- `repository`:
  - `InvoiceRepository`
  - `InvoiceNumbers`: one PostgreSQL upsert (`insert … on conflict do update … returning`). It creates or increments the tenant's counter row and keeps the row locked until the transaction ends.
- Tables:
  - `invoice`: `(tenant_id, customer_id)` references `customer(tenant_id, id)`, with a unique key on `(tenant_id, number)` and a `version` column
  - `invoice_line_item`: `(tenant_id, invoice_id)` references `invoice(tenant_id, id)`
  - `invoice_number_counter`
- An invoice that names another tenant's customer gets 404, the same as a customer that doesn't exist.

### `audit`

- `AuditService`: `entriesForInvoice(InvoiceId)` in the current tenant
- `dto`: `AuditEntryDetails`
- `web`: `AuditController`: `GET /api/audit-entries?invoiceId=…`. Another tenant's invoice returns an empty list, the same as an invoice that doesn't exist, so `audit` doesn't need to call `invoice`.
- `service`:
  - `InvoiceAuditListener`: one `@ApplicationModuleListener` method for the sealed `InvoiceEvent` type, which covers all four events
  - `AuditRecorder`: writes the entry and skips an event id it has already recorded. The listener and the module test both call it.
  - `AuditServiceImpl`
- `persistence`: `AuditEntry`: event id, tenant, invoice, action, user, time, and the changes stored as `jsonb`
- `repository`: `AuditEntryRepository`, with insert and tenant-scoped reads only
- Table: `audit_entry`, insert-only, with a unique key on `event_id`, so an event the registry resubmits is skipped rather than written twice
- The `event_publication` table is created by Flyway from the PostgreSQL DDL in the Spring Modulith appendix. `spring.modulith.events.republish-outstanding-events-on-restart` is on, because the demo runs as a single instance.

### Dependency graph

As the verification test confirms and `Documenter` draws it:

- `tenant` → `base`
- `customer` → `base`, `tenant`
- `invoice` → `base`, `tenant`, `customer`
- `audit` → `tenant`, `invoice` (it listens to invoice events)

## Tests

There are 68 in all. PostgreSQL is a `@ServiceConnection` container (`postgres:19-alpine`) declared in `TestcontainersConfiguration`, which every database test imports. Spring's context cache reuses the container for tests that share a context. Each test creates its own tenants with random names, so tests don't depend on each other's data.

### 1. Architecture: `ModularityTests`

1. `ApplicationModules.of(InvoicingApplication.class).verify()` passes.
2. `Documenter` writes the module diagrams and canvases to `build/spring-modulith-docs`.
3. **Proof the test bites (checked by hand, not committed):**
   - A temporary field in `invoice` with a type from `customer`'s internals failed the test with "Module 'invoice' depends on non-exposed type … within module 'customer'".
   - After the restructure, the same check with `customer.repository.CustomerRepository` failed the same way.

### 2. Domain unit tests (no Spring): `invoice/persistence/InvoiceTest`

1. Totals:
   - a line total is quantity × unit price, rounded half-up to cents
   - the invoice total is the sum of the rounded line totals
   - a draft without lines totals zero
   - updating a draft replaces its lines and total
2. Sending: allowed for a draft with a line. Refused for a draft without lines, and for an invoice already sent.
3. Overdue: refused on or before the due date and allowed after it. Refused for a draft.
4. Paying: sent → paid and overdue → paid record the paid date. Draft → paid is refused, and a paid invoice can't change status again.
5. Editing and deleting:
   - a draft can be deleted
   - only drafts can be edited or deleted
   - a due date before the issue date is refused

### 3. Module tests: `@ApplicationModuleTest` in standalone mode, against PostgreSQL

**`TenantModuleTests`**

1. Creating a tenant keeps the given currency.
2. Adding a user stores a BCrypt hash, never the plain password.
3. A username already used by another tenant is refused.
4. `currentTenant()` and `currentUser()` return the signed-in user's tenant and user.
5. Both fail when nobody is signed in.

**`CustomerModuleTests`** (`TenantService` replaced with a `@MockitoBean`)

1. Customers are created in, and listed from, the current tenant only.
2. A customer can be updated.
3. Reading or updating another tenant's customer throws `CustomerNotFoundException`, and the customer is unchanged.

**`InvoiceModuleTests`** (`TenantService` and `CustomerService` replaced with `@MockitoBean`s)

1. `createDraft` publishes `InvoiceCreated`, asserted with `AssertablePublishedEvents`.
2. `send` publishes `InvoiceStatusChanged` from draft to sent.
3. Updating and deleting a draft publish `InvoiceUpdated` and `InvoiceDeleted`.
4. Invoice numbers run in sequence per tenant, and each tenant starts at `INV-000001`.
5. Ten drafts created at the same time in one tenant get ten different numbers.
6. An update carrying a stale version throws `InvoiceVersionConflictException`.
7. An unknown customer throws `CustomerNotFoundException`, and no invoice is saved.

**`AuditModuleTests`** (`TenantService` replaced with a `@MockitoBean`)

1. Publishing `InvoiceStatusChanged` with the Scenario API (`scenario.publish(...).andWaitForStateChange(...)`) writes one audit entry with the old and new status.
2. Recording the same event twice leaves exactly one entry.
3. Another tenant's entries are not returned.

### 4. Database constraint test: `CrossTenantConstraintTests`

This test uses plain JDBC, going around the application on purpose.

1. Inserting an invoice for tenant B that points at tenant A's customer fails on `invoice_customer_fk`.
2. Inserting a line item for tenant B under tenant A's invoice fails on `invoice_line_item_invoice_fk`.

### 5. Tenant isolation over HTTP: `TenantIsolationIntegrationTests`

These tests start the full application on a random port with PostgreSQL. Tenant A (user `alice`) has a customer, a draft invoice, and a sent invoice that is past due and has audit entries. Each of Bob's requests below would succeed if he were Alice. Tenant B is `bob`.

1. Bob's customer list doesn't contain A's customer.
2. Bob's `GET` of A's customer returns 404.
3. Bob's `PUT` to A's customer returns 404, and Alice still sees the original values.
4. Bob's invoice list doesn't contain A's invoices.
5. Bob's `GET` of A's invoices returns 404.
6. Bob's `PUT` to A's draft returns 404, and the draft is unchanged.
7. Bob's `DELETE` of A's draft returns 404, and the draft still exists.
8. Bob's `send`, `mark-overdue` and `mark-paid` on A's invoices return 404. The status is unchanged and no audit entry is added.
9. Bob raising an invoice against A's customer returns 404, and no invoice is created in either tenant.
10. Bob reading the audit entries for A's invoice gets an empty list.
11. A `tenantId` field set to A's id in Bob's request body is ignored: the customer is created in B and Alice can't see it.
12. A request with no credentials returns 401, and so does a request with a wrong password.
13. Alice still sees her own invoices.

### 6. API behaviour: `CustomerApiIntegrationTests`, `InvoiceApiIntegrationTests`

1. `GET /api/tenant` returns the signed-in user's tenant.
2. Customer create (201 with a `Location` header), read, update and list. An invalid customer returns 400.
3. A full invoice lifecycle (draft → sent → overdue → paid) shows the right totals and status at each step. The audit endpoint then lists the four changes in order.
4. A draft can be updated and deleted, and the audit trail records creation, the update and the deletion.
5. Editing or deleting a sent invoice returns 409, and so do invalid status changes, such as sending a draft with no lines.
6. A `PUT` with a stale version returns 409.
7. An unknown customer returns 404.
8. Invalid input returns 400 with Problem Details:
   - a blank description
   - zero or negative quantity
   - a negative price
   - a due date before the issue date

## Local setup and CI

- **Compose files:**
  - `docker/docker-compose.yaml` holds PostgreSQL 19 with a health check, and nothing else.
  - `docker/docker-compose.alt.yaml` includes it and adds the app, built from `docker/Dockerfile` on every `up` (`pull_policy: build`).
- **Running it:** `./gradlew bootRun` starts `docker/docker-compose.yaml` through Spring Boot's Docker Compose support, then runs the app on the local JDK with the `demo` profile.
- **Demo data:**
  - two tenants, with one user and one customer each
  - inserted by a repeatable Flyway migration in `db/demo`, with precomputed BCrypt hashes
  - the usernames and passwords are listed in the README
- **CI:** `.github/workflows/ci.yml` runs on every push and pull request. It has two jobs:
  - The build job checks out the code and sets up Temurin 25 and `gradle/actions/setup-gradle`, which also validates the wrapper. It then runs `./gradlew build`.
  - The second job builds the Docker image.
- **README:** what the project is, how to run it, the demo users and passwords, example `curl` calls, the module layout, how isolation is tested, and a link to the design.

## How it was built

1. **Skeleton.** The Gradle build, the application class, the Testcontainers configuration and `ModularityTests`. The build was green.
2. **API first.** Each module's API types: interfaces, records, events and exceptions. The implementations threw `UnsupportedOperationException`.
3. **Tests.** All the tests, then a red run: 62 of 64 failed, on the stubs, the missing tables and the missing security beans. Only the two modularity tests passed. Four more tests were added during implementation, for 68 in all.
4. **Implementation.** Migrations, entities, services, controllers and security, module by module (`tenant`, `customer`, `invoice`, `audit`), until the full build was green.
5. **The rest.** Compose, demo data, CI and the README, all checked by running the app and calling the API with `curl`.

## Changes after approval

- **Invoice numbers.** One PostgreSQL upsert replaced the planned `PESSIMISTIC_WRITE` counter entity, because the upsert also handles a tenant's first two invoices arriving at the same moment.
- **Audit listener.** One listener method on the sealed `InvoiceEvent` replaced one method per event.
- **Module layout.** The single `internal` package became `web`, `service`, `persistence`, `repository` and `dto`. `dto` is published as a named interface.
- **Exceptions and errors.**
  - The exceptions moved out of the modules' APIs into the shared, open `base` module.
  - Each now extends `NotFoundException` or `ConflictException`.
  - One handler in `base/web` replaced the per-module exception handlers.
- **Local setup.** `./gradlew bootRun` replaced `docker compose up --build` as the main way to run the demo. The all-Docker option moved to `docker/docker-compose.alt.yaml`.

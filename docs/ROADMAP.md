# SmartCampus Project Roadmap

This checklist tracks the SmartCampus application and deployment work. Each completed workflow should have tests and documentation.

## Project snapshot

The Java 17 server routes requests through controllers, with PostgreSQL queries in repositories. It serves the React application and a versioned JSON API on the same origin. A small HTML login and dashboard remain available in Java-only builds. See the [README](../README.md) for setup and the [HTTP tests](../tests) for the supported workflows. Jira notes describe earlier sprints.

## Phase 1 — Stabilize the backend and authentication

- [x] Route login through AuthService and remove duplicate authentication paths.
- [x] Remove simulated login accounts and fail closed when the database is unavailable.
- [ ] Store password hashes, migrate demo data, and keep passwords out of logs.
- [x] Expire sessions after four hours, invalidate them on logout, and set `HttpOnly` and `SameSite=Lax` on session cookies. Enable `Secure` with `COOKIE_SECURE=true` for HTTPS.
- [x] Check sessions and enforce roles on the server for protected endpoints and dashboards.
- [x] Escape untrusted values in rendered HTML and return clear, non-sensitive errors instead of silently hiding database failures.
- [x] Test valid and invalid login, database failure, session expiry, logout, and role access.
- [ ] Implement and test tracking of repeated failed logins.
- [ ] Add database migration/versioning rather than relying only on one initialization SQL script.

**Done when:** credentials cannot bypass the database, passwords are hashed, access is role-checked, and automated tests cover authentication and session behavior.

## Phase 2 — Define a stable backend contract

- [x] Serve the JSON API and keep a minimal Java-only fallback.
- [ ] For frontend integration, define versioned API routes and document methods, payloads, response schemas, validation errors, and status codes.
- [x] Expose session and dashboard JSON for all three roles. The UI posts a login form and uses the logout redirect.
- [x] Define a consistent error response and input-validation approach.
- [x] Add integration tests that exercise the real HTTP handlers and a test database.
- [x] Update the README so routes, login flow, Java version, database setup, and health checks match the implementation.

**Done when:** a frontend developer can implement against documented examples without reading handler internals, and API behavior is tested.

## Phase 3 — Complete core campus workflows

- [ ] Review `docs/backlog-jira.md`; reconcile ticket states with actual code and tests.
- [x] Implement room listing and search, including filters, validation, and role permissions.
- [x] Implement room reservation and cancellation with conflict prevention and clear rules for who may manage a reservation.
- [x] Add the required room/reservation database tables, models, repository/service logic, handlers or API routes, and automated tests.
- [ ] Turn dashboard summaries into useful workflows where required: inspect which course, schedule, exam, grade, meeting, and announcement actions are in scope.
- [ ] Add pagination and safe filtering for potentially large lists.

**Done when:** each agreed workflow works end-to-end with database persistence, authorization, error handling, and tests.

## Phase 4 — Add the separate frontend

- [x] Build the React application in the separate frontend directory.
- [x] Serve React and Java from the same origin with session cookies and a required header for API writes.
- [ ] Build shared layout, navigation, accessible form controls, loading/empty/error states, and responsive styles.
- [x] Implement login/logout and session-expiry handling against the backend contract.
- [x] Build student, professor, and admin dashboards with server-side authorization.
- [x] Add room search, reservation, and cancellation screens after the backend workflows are ready.
- [ ] Add frontend tests for key flows and accessibility basics; add an end-to-end smoke test for login and one protected workflow.
- [x] Configure production builds and serve the frontend through a documented deployment route.

**Done when:** all three roles can complete their agreed tasks through the browser, protected data remains server-authorized, and the UI works at mobile and desktop sizes.

## Phase 5 — Reliable delivery and operations

- [ ] Run `mvn clean verify` in CI and publish test results; add frontend checks/build once the frontend exists.
- [ ] Separate image build/publish from environment deployment and require explicit deployment environments/approval where appropriate.
- [ ] Replace fixed sleeps with health/readiness checks and make deployment failures visible.
- [ ] Validate Compose and Kubernetes manifests; fix invalid environment references and confirm probes/resources/secrets are configured correctly.
- [ ] Resolve session storage before running multiple API replicas (shared session store or stateless authentication with an explicit security design).
- [ ] Keep secrets out of source, images, and committed manifests; document local secret setup and rotation.
- [ ] Add structured logs, request correlation, and operational health/readiness endpoints without exposing credentials or sensitive user data.
- [ ] Document backup/restore and database upgrade procedures.

**Done when:** clean CI builds pass, deployments become ready through health checks, and multi-instance behavior is deliberate and tested.

## Phase 6 — Release readiness

- [ ] Create a fresh-install guide and verify it on a clean environment.
- [ ] Add a demo-data/reset procedure that cannot accidentally run against production.
- [ ] Review authorization, validation, accessibility, and error messages across all roles.
- [ ] Run the complete backend/frontend test suites and deployment smoke tests.
- [ ] Record known limitations, supported versions, and release notes.

## Next milestone

Migrate the demo credentials to password hashes, add failed-login tracking, and run the HTTP workflows against an isolated PostgreSQL instance in CI.

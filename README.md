# WorkTrail

WorkTrail is a workplace-learning and internship management application. It provides organisation registration, account activation, role-based workspaces, internship tracking, digital logbooks, supervisor review, notifications, reminders and monthly PDF reports.

## Repository layout

- `backend/` - Spring Boot REST API, PostgreSQL persistence, Flyway migrations and integration tests.
- `frontend/` - React, TypeScript and Vite application.
- `frontend/functions/api/` - Cloudflare Pages Function that proxies `/api/*` requests to the backend.

## Technology

- Java 25 and Spring Boot
- Spring Security with server-side sessions and CSRF protection
- Spring Data JPA, Hibernate and PostgreSQL
- Flyway database migrations
- React, TypeScript and Vite
- Cloudflare Pages frontend hosting and Render backend hosting (current deployment arrangement)

## Local development

### Backend

Requirements:

- JDK 25
- Maven 3.9 or newer
- PostgreSQL

Create a local PostgreSQL database named `kgosix_learn`. Configure the following environment variables in your shell or IDE run configuration. Do not commit real values:

- `DB_USERNAME`
- `DB_PASSWORD`
- `WORKTRAIL_FRONTEND_URL` (optional; defaults to `http://localhost:5173`)
- `BREVO_API_KEY` (optional for local development)
- `BREVO_SENDER_EMAIL` (optional for local development)
- `BREVO_SENDER_NAME` (optional; defaults to `WorkTrail`)

From `backend/`, run:

```bash
mvn spring-boot:run
```

The API listens on port `8081` by default. The application validates the schema with Hibernate and applies versioned migrations through Flyway. Do not change production database schema manually.

### Frontend

Requirements: Node.js 22 or newer and npm.

From `frontend/`, run:

```bash
npm ci
npm run dev
```

The Vite development server normally listens on port `5173`.

## Tests and quality checks

Backend integration tests use the dedicated PostgreSQL database `kgosix_learn_test` and the `test` Spring profile. Set `DB_USERNAME` and `DB_PASSWORD` for that database before running:

```bash
cd backend
mvn test
```

Frontend checks:

```bash
cd frontend
npm ci
npm run lint
npm run build
```

Never point automated tests at the production database.

## Production configuration

The production backend expects these environment variables:

- `DB_URL` (JDBC PostgreSQL URL)
- `DB_USERNAME`
- `DB_PASSWORD`
- `BREVO_API_KEY`
- `BREVO_SENDER_EMAIL`
- `BREVO_SENDER_NAME`
- `R2_ENABLED` (optional; defaults to `false`)
- `R2_ENDPOINT` (required only when evidence storage is enabled)
- `R2_ACCESS_KEY` (required only when evidence storage is enabled)
- `R2_SECRET_KEY` (required only when evidence storage is enabled)
- `R2_BUCKET` (required only when evidence storage is enabled)
- `PORT` (provided by the hosting platform)

The production profile uses `spring.jpa.hibernate.ddl-auto=validate`, HTTPS-only session cookies and generic server error responses. Keep secrets in the hosting provider's environment-variable manager, not in source control or support messages.

The frontend Pages Function currently forwards API requests to `https://kgosix-learn.onrender.com`. If the backend hostname changes, update that proxy target and test login, CSRF, logout and email-link flows before releasing the frontend.

## Current feature boundaries

The current source includes organisation registration and activation, organisation/user administration, invitations, internship creation and tracking, intern logbooks, supervisor review, notifications, reminders and monthly PDF reports.

The platform administrator dashboard reads aggregate counts from a dedicated platform-only endpoint. Platform administrators also have a read-only, searchable, paginated internship oversight screen. The development copy adds organisation-scoped HR verification, private logbook photo evidence, stipend agreements, manual payment records and a monthly stipend payment-register CSV export.

Evidence uploads use a private S3-compatible object store configured for Cloudflare R2. Storage is disabled by default. To enable it, create a private R2 bucket and set `R2_ENABLED=true`, `R2_ENDPOINT`, `R2_ACCESS_KEY`, `R2_SECRET_KEY` and `R2_BUCKET` in the backend hosting environment. Never put these values in source control or ChatGPT. Uploaded files are limited to five JPEG/PNG images per entry, 5 MB each. Malware scanning and a formal retention/deletion process still need to be configured before production use.

Stipend agreements are recorded in ZAR. Payment records are entered manually and can be exported as a monthly CSV register. WorkTrail does not initiate bank transfers or calculate PAYE, UIF, SDL or statutory payroll. Payroll calculations and statutory reporting require a separately scoped South African payroll/legal review.

The Terms and Conditions and Privacy Policy pages are explicitly marked as demonstration drafts. They must receive appropriate South African legal and privacy review before commercial use. Do not remove those warnings or treat the pages as final legal advice.

## Safety rules for development

1. Work on a separate feature branch. Do not develop directly on `main`.
2. Do not commit `.env` files, credentials, database dumps, production logs or personal data.
3. Do not run schema resets, destructive migrations or tests against production.
4. Review Flyway migrations and security rules before merging backend changes.
5. Deploy only after local build checks, automated tests and a production-safe review.

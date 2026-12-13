# Goodtimes — Event Ticket Booking

A full-stack event discovery and ticket booking application built for the Incubyte assessment. Users can search events, choose seats from a theater-style map, book tickets, and manage their bookings. Administrators can manage events and seat inventory.

## Features

- React single-page interface with responsive event discovery, search, sign-in/sign-up, user bookings, and admin tools.
- Theater-style seat map with available, selected, and booked seats.
- REST API with JWT authentication and role-based access for administrators.
- PostgreSQL persistence with Flyway migrations; booking inventory changes are transactional.
- Auditable records capture creation and last-update timestamps plus the responsible actor across users, events, bookings, and individual booked seats.
- Booking totals preserve the ticket price at booking time; cancellation restores seats when allowed.
- GitHub Actions scheduled health ping for the Render API (setup described below).

## Technology

- Frontend: React 19, TypeScript, Vite, Tailwind CSS 4, Sonner.
- Backend: Java 17, Spring Boot, Spring Security, Spring Data JPA, JJWT.
- Database: PostgreSQL (Supabase in the current development setup) and Flyway.
- Tests: JUnit, Mockito, Spring MockMvc, and H2 for isolated test runs.

The original brief listed Node.js/TypeScript, Python, or Ruby for the API. The assessment organizer later clarified that there is no fixed stack and that candidates may use a stack they are comfortable with; this project uses Spring Boot.

## Run locally

### Requirements

- Java 17+
- Node.js and npm
- PostgreSQL database (Supabase or local PostgreSQL)

### Backend

1. Copy `booking/.env.example` to `booking/.env` and fill in the database password and a private JWT secret. Spring Boot does not automatically load `.env`, so export these values in your shell or add them to your IDE run configuration. Do not commit real credentials.
2. Set `SUPABASE_DB_URL`, `SUPABASE_DB_USERNAME`, `SUPABASE_DB_PASSWORD`, and `JWT_SECRET`. Set `FRONTEND_ORIGIN` if the frontend does not run at `http://localhost:5173`.
3. From `booking/`, start the service:

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

   On macOS/Linux, use `./mvnw spring-boot:run`.
4. The API is available at `http://localhost:8080`. Flyway applies migrations at startup; Hibernate validates the schema.

New signups receive the `USER` role. Public signup cannot grant admin access; assign admin roles through a controlled database/admin provisioning step.

### Frontend

1. In `booking-frontend/`, install dependencies and configure the API URL if needed:

   ```sh
   npm install
   # Optional: set VITE_API_URL=http://localhost:8080
   npm run dev
   ```
2. Open the local URL printed by Vite.

## API overview

All routes are under `/api`. `Authorization: Bearer <JWT>` is required for protected routes.

| Method | Route | Access | Purpose |
| --- | --- | --- | --- |
| POST | `/auth/register` | Public | Register a user |
| POST | `/auth/login` | Public | Sign in and receive a JWT |
| GET | `/events` | Public | List upcoming events |
| GET | `/events/search` | Public | Search and filter events |
| GET | `/events/{id}/seats` | Public | Read seat availability |
| POST | `/events` | Admin | Create an event |
| PUT | `/events/{id}` | Admin | Update an event |
| DELETE | `/events/{id}` | Admin | Delete an event |
| POST | `/events/{id}/add-seats` | Admin | Increase seat inventory |
| POST | `/events/{id}/book` | User | Book tickets (request includes ticket count and selected seat numbers) |
| GET | `/bookings/me` | User | List the signed-in user's bookings |
| POST | `/bookings/{id}/cancel` | Booking owner | Cancel before the event starts |

The API rejects duplicate event codes, invalid ticket counts, sold-out or past events, unavailable seats, unauthorized booking cancellation, and repeated cancellation. A successful booking records the user, event, selected seats, ticket count, price total, timestamp, and status.

## Database migrations

Flyway migrations are in `booking/src/main/resources/db/migration`. They create the account, event, booking, and seat-booking schema. `V5__add_audit_fields.sql` adds audit metadata without rewriting previously applied migrations and backfills existing records as created by `system` at migration time. Schema changes should be added as new versioned migrations rather than editing migrations already applied to a shared database.

## Code quality and data integrity

- A shared JPA auditing base class keeps `created_at`, `updated_at`, `created_by`, and `updated_by` consistent across users, events, bookings, and booked-seat rows.
- The audit actor comes from the authenticated Spring Security principal. System-created work without an authenticated principal is recorded as `system`.
- Booked seats are modeled as auditable child entities, so seat-level changes are traceable instead of being stored as an untracked element collection.
- Flyway owns schema evolution, while Hibernate validates the mapped schema at startup (`ddl-auto=validate`).
- Existing API response DTOs remain unchanged; audit metadata stays internal to persistence.

## Verification

Run the checks from the repository root:

```powershell
cd booking
.\mvnw.cmd test
cd ..\booking-frontend
npm run build
npm run lint
npm test
```

Latest local verification on 2026-12-13: backend **35 tests passed, 0 failures, 0 errors, 0 skipped**; frontend **4 tests passed**, production build passed, and lint passed. Frontend tests cover event discovery and filtering, sold-out booking state, account menu/sign-out, and malformed-email validation. Backend tests use an isolated in-memory H2 database; runtime uses PostgreSQL. This is a test report, not a claim of complete code coverage. The backend suite includes auth/password/JWT validation, event operations and validation, booking totals/inventory rules, cancellation ownership/timing/restoration, HTTP auth/role access, and concurrent inventory protection.

### Concurrent booking regression check

`BookingConcurrencyTest` releases 10 simultaneous one-ticket requests against an event with 5 seats. With the event-row lock enabled, exactly 5 bookings are confirmed and the remaining 5 requests are rejected. As a regression control, the test was run after temporarily removing the repository's pessimistic lock; it failed because all 10 bookings were confirmed for 5 seats. Restoring `PESSIMISTIC_WRITE` returned the test to green. Run it with `cd booking; .\mvnw.cmd -Dtest=BookingConcurrencyTest test`. This verifies the test detects overbooking on H2; the runtime database is PostgreSQL.

The original commit history has not been rewritten to imply a red-green sequence that did not happen. The new concurrency regression check records its failing unlocked control and passing locked implementation, while the broader earlier TDD history remains a process gap.

## Deployment

Deployment configuration is included for a Docker-based Render backend and a Vercel frontend rooted at `booking-frontend/`.

### Live deployment

- Frontend: [https://goodtimes-event-booking.vercel.app](https://goodtimes-event-booking.vercel.app)
- Backend API: [https://goodtimes-booking-api.onrender.com](https://goodtimes-booking-api.onrender.com)
- Health check: [https://goodtimes-booking-api.onrender.com/actuator/health](https://goodtimes-booking-api.onrender.com/actuator/health)

The live health check returned `UP`, and `GET /api/events` returned the seeded upcoming events during deployment verification. Vercel production deployment completed successfully with `VITE_API_URL` set to the Render API origin. The GitHub Actions keepalive workflow was manually run successfully after adding the `RENDER_HEALTH_URL` repository secret; its scheduled trigger is every 10 minutes.

### Render backend

Create a Render Blueprint from this repository and select `render.yaml`. Configure its prompted secrets: `SUPABASE_DB_URL`, `SUPABASE_DB_USERNAME`, `SUPABASE_DB_PASSWORD`, and `FRONTEND_ORIGIN` (the deployed Vercel origin). `JWT_SECRET` is generated by the Blueprint. Set the public API URL as Vercel's `VITE_API_URL`, then redeploy the frontend.

The backend uses a small Hikari connection pool by default (`DB_POOL_SIZE=3`, `DB_MIN_IDLE=1`) to leave room under Supabase's session-mode connection limit during overlapping deploys. These can be overridden through Render environment variables if the database plan changes.

On Render's Free plan, a service may spin down after 15 minutes without inbound requests, and its next request can wait about a minute while it starts. The scheduled workflow at `.github/workflows/render-keepalive.yml` requests `/actuator/health` every 10 minutes. Add the GitHub Actions repository secret `RENDER_HEALTH_URL` with the full health URL, for example `https://<render-service>.onrender.com/actuator/health`, and enable Actions for the repository. GitHub scheduled runs can be delayed or skipped, and Render can restart or suspend a Free service independently, so this is a best-effort keep-warm ping, not an uptime guarantee. A paid Render instance does not spin down on idle.

### Vercel frontend

Import this repository as a Vercel project, set the root directory to `booking-frontend`, use the Vite framework defaults, and add `VITE_API_URL` with the Render API origin. Configure the Render `FRONTEND_ORIGIN` to the resulting Vercel origin for browser CORS. Redeploy the frontend after both values are set.

### Screenshots

The screenshots were captured from the production preview build. Discovery and seat availability use the running backend; the admin dashboard screenshot uses clearly synthetic preview data.

#### Event discovery

![Goodtimes event discovery page](screenshots/event-discovery.png)

#### Seat selection

![Cinema seat selection with one seat selected](screenshots/seat-selection.png)

#### Admin dashboard

![Admin dashboard with synthetic preview data](screenshots/admin-dashboard.png)

## My AI Usage

I used OpenAI Codex (ChatGPT) to review the brief and project, discuss the architecture, draft and revise parts of the Spring Boot API and React interface, add JWT authentication and Flyway schema changes, implement seat selection, troubleshoot database and authentication issues, and prepare test and deployment documentation. I also used the frontend-design guidance available in Codex when refining the interface. The Subscription Billing System repository was consulted as a reference for a straightforward JWT pattern; its microservice structure was not used.

AI suggestions were a starting point. I inspected the changes, ran the automated tests and frontend checks listed above, and used the failures and integration issues to guide further edits. AI accelerated repetitive implementation and debugging; I still need to be ready to explain the API rules, database model, authentication, tests, and deployment choices myself.

## AI conversation history

The assessment requires a complete, unedited export of every AI session in `prompts/` (or public share links). This workspace currently has no exact conversation export files in that folder. Add the original exports for every assessment session before submission; do not replace them with this README's summary. Redact only credentials, personal information, and local paths as allowed by the brief.

## Git and assessment notes

Use descriptive commits and include the AI co-author trailer required by the assessment for AI-assisted commits. The repository's history should be reviewed against the assessment's fresh-repository and TDD expectations before submission; the current history does not demonstrate a complete red-green-refactor sequence.

See [ASSESSMENT_CHECKLIST.md](ASSESSMENT_CHECKLIST.md) for the requirement-by-requirement status.

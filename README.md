# Goodtimes — Event Ticket Booking

A full-stack event discovery and ticket booking application built for the Incubyte TDD assessment.

## Stack

- Backend: Java 17, Spring Boot, Spring Security, Spring Data JPA, JWT (JJWT)
- Database: PostgreSQL with Flyway migrations
- Frontend: React, TypeScript, Vite, Tailwind CSS 4, Sonner notifications

## Run locally

### Backend

1. Use the project’s Supabase PostgreSQL database or another PostgreSQL database. Copy `booking/.env.example` as a reference and set `SUPABASE_DB_URL`, `SUPABASE_DB_USERNAME`, `SUPABASE_DB_PASSWORD`, and a `JWT_SECRET` of at least 32 bytes in your shell. Set `FRONTEND_ORIGIN` if the frontend uses another origin. Do not commit real credentials.
2. Flyway applies the versioned schema migrations on startup; Hibernate validates the schema and does not create/update tables.
3. From `booking/`, run `./mvnw spring-boot:run` (Windows: `mvnw.cmd spring-boot:run`). Flyway applies the schema migration at startup.
4. API base URL: `http://localhost:8080`. Auth endpoints are `/api/auth/register` and `/api/auth/login`.

New accounts receive the `USER` role. Admin roles must be assigned through a controlled database/admin provisioning step; public registration cannot set the role. Admin API routes require a JWT with the admin role.

### Frontend

1. From `booking-frontend/`, run `npm install`.
2. Optionally set `VITE_API_URL` (defaults to `http://localhost:8080`).
3. Run `npm run dev` and open the URL printed by Vite.

The discovery screen uses clearly labeled sample preview events while the API is unavailable. Live event, booking, and authentication calls use the backend endpoints.

## Current implementation and verification

Implemented so far: JWT registration/login, role-protected event administration endpoints, upcoming event listing/search, booking/cancellation endpoints, seat locking, versioned Flyway migrations for users/events/bookings, Supabase connection configuration, and the event discovery/auth/booking frontend foundation.

- Backend compile: passed with `mvnw -q -DskipTests compile`.
- Supabase runtime startup: passed; Flyway applied versions 1–3 and Hibernate validated the mapped schema.
- Manual auth smoke check: seeded admin signed in, authenticated `GET /api/events` returned HTTP 200, and the Vite origin preflight returned the configured CORS headers. The events table is currently empty.
- Frontend production build: passed with `npm run build`.
- Frontend lint: passed with `npm run lint`.
- Backend behavior test suite: not implemented/run yet; build it in red-green-refactor slices before final submission.
- Screenshots: add final application screenshots here before submission.

## My AI Usage

I used OpenAI Codex (ChatGPT) to review the assessment and project boilerplate, plan the application structure, draft and refine authentication, event and booking backend code, create the initial Flyway schema, and build the React interface. I reviewed the generated changes and ran the compile, frontend build, and lint checks listed above. I also consulted Anthropic's `frontend-design` skill for visual design guidance and the React best-practices guidance for component and accessibility decisions.

I reviewed my earlier Subscription Billing System project as a reference for a simple JWT approach. The assessment code here is implemented as one Spring Boot application rather than copying its microservice layout. I will be prepared to explain that reference and the implementation choices in the interview.

Reflection: replace this paragraph with your own account of what AI sped up, what you changed after reviewing its suggestions, and what you learned. Keep the reflection truthful and specific to your experience.

## AI conversation history

The assessment requires every AI conversation used for this project to be preserved in `prompts/` exactly as exported, or as public share links. This workspace does not have an automatic conversation export in the repository. Add the complete, unedited exports for every assessment session before submission. Do not submit a summary in their place. Redact only credentials, personal information, and local paths as the assessment permits.

## Assessment checklist

Track requirements in [ASSESSMENT_CHECKLIST.md](ASSESSMENT_CHECKLIST.md). Items that are not yet implemented or verified remain unchecked.

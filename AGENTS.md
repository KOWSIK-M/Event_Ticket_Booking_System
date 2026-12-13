# Event Ticket Booking System collaboration guide

This repository is an assessment project. The user owns the product decisions and should understand and be able to explain all submitted code. Help collaboratively: inspect the existing implementation before changing it, explain non-obvious choices, and prefer small, reviewable changes over broad rewrites.

## Current stack and layout

- Backend: Java 17, Spring Boot, Maven, package root `com.incubyte.booking` under `booking/`.
- Frontend: React 19, TypeScript, Vite, Tailwind CSS 4 under `booking-frontend/`.
- The frontend and backend are separate projects in one Git repository.
- Do not assume a feature exists just because a folder is planned. Inspect the current files first.

## Implementation conventions

- Backend package by feature (`auth`, `events`, `bookings`) under `com.incubyte.booking`.
- Within features, use clear roles such as `controller`, `service`, `repository`, `entity`, `dto`, and `exception`; avoid oversized classes and thin abstractions with no use.
- Java types use `PascalCase`; methods and fields use `camelCase`; constants use `UPPER_SNAKE_CASE`.
- React components and type names use `PascalCase`; variables and functions use `camelCase`; keep API calls in a small client/service layer.
- Database tables and columns use `snake_case`. Schema changes must be repeatable through versioned Flyway migrations; never rely on a manually prepared local database.
- Use request/response DTOs rather than exposing persistence entities from REST controllers. Keep controllers focused on HTTP mapping and validation; put business rules in services.
- Use `BigDecimal` for ticket prices and totals. Store booking-time price and total on the booking so later event price changes do not rewrite history.
- Make booking and cancellation seat updates transactional. Prevent concurrent bookings from overselling; add tests for the chosen locking/atomic update approach.
- Public registration must not let a caller assign themselves an admin role.
- Use clear, consistent API errors for validation, duplicate event codes, unavailable seats, past events, unauthorized ownership, and invalid cancellation.

## TDD and verification

- Follow red-green-refactor in small behavioral slices: add a focused failing test, implement the minimum, then refactor.
- Prioritize tests for business rules and service behavior, then controller/security/API integration where useful. Do not add unrelated tests or claim tests passed without running them.
- Flyway migrations and meaningful unit/integration tests are important assessment deliverables. Track schema and behavior added before they are implemented so they are not forgotten.
- Before making a change, inspect `git status` and preserve unrelated user edits. Avoid generated output (`target/`, `node_modules/`, `dist/`) in commits.

## Git and AI disclosure

- Use focused commits with Conventional Commit subjects, for example `feat(bookings): add cancellation rules` or `test(events): cover duplicate event codes`.
- For commits that used AI, follow the assessment's required AI co-author trailer exactly. Keep an honest body describing AI's contribution and the user's review; do not invent attribution details.
- The assessment requires complete, unedited AI conversation histories in root `prompts/`, plus a README `My AI Usage` section. Remind the user to preserve/export each session. Never fabricate or silently summarize a history file.
- Do not push, publish, deploy, or send messages unless the user explicitly asks for that action in the current context. For a requested push, review status, branch, commits, and remote before pushing; never include unrelated changes without checking with the user.

## Working style

- Explain changes in plain language and keep the user involved in backend design choices so they can discuss the work in an interview.
- Keep assessments honest: identify gaps and risks instead of calling starter boilerplate complete.
- Do not add features, dependencies, tests, or broad configuration changes beyond the requested scope without explaining why.

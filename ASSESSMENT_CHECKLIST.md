# Event Ticket Booking System Assessment Checklist

Use this as the working completion tracker. Check an item only after the feature or deliverable is implemented and verified. The brief's later note says there is no fixed stack; the written brief's backend list does not name Java, so keep the written approval for Spring Boot with the submission.

## Backend API and data

- [x] Connect to persistent Supabase PostgreSQL; connection and schema validation succeeded.
- [x] Define the user, event, and booking schema with versioned Flyway migrations (`V1`–`V3`), applied to Supabase.
- [x] Add temporary Supabase demo accounts (one admin, two users); credentials are shared separately and are not stored in the repository.
- [x] Store event ID, unique event code, name, venue, category, date/time, ticket price, and available seats.
- [x] Register users and log them in.
- [x] Secure protected endpoints with token-based authentication (JWT).
- [x] Ensure public registration cannot grant admin privileges.
- [x] `POST /api/auth/register`
- [x] `POST /api/auth/login`
- [x] `POST /api/events` — admin adds an event.
- [x] `GET /api/events` — list upcoming events.
- [x] `GET /api/events/search` — filter by name, venue, category, date range, and price range.
- [x] `PUT /api/events/{id}` — admin updates an event.
- [x] `DELETE /api/events/{id}` — admin deletes an event.
- [x] `POST /api/events/{id}/book` — book requested ticket count and reduce seats.
- [x] `POST /api/events/{id}/add-seats` — admin adds seats.
- [x] `GET /api/bookings/me` — return the authenticated user's bookings.
- [x] `POST /api/bookings/{id}/cancel` — booking owner cancels their booking.

## Business rules

- [x] Event codes are unique; duplicate codes on create and update return a clear error.
- [x] Ticket quantity is a whole number of at least 1 and cannot exceed available seats.
- [x] Invalid booking requests leave available seats unchanged.
- [x] Past or already-started events cannot be booked.
- [x] Successful booking records user, event, ticket count, booking-time ticket price, total, booking timestamp, and status (`confirmed` or `cancelled`).
- [x] Cancellation is limited to the booking owner and allowed only before the event starts.
- [x] Cancellation marks the booking cancelled and restores its seats.
- [x] A cancelled booking cannot be cancelled again.
- [x] Booking/cancellation seat updates use database transactions and row locks.

## Frontend

- [x] Build a responsive SPA using React, HTML5, CSS3, and Tailwind.
- [x] Registration form.
- [x] Login form.
- [x] Homepage/dashboard showing upcoming events (sample preview is used until API is reachable).
- [x] Search and filter UI for name, venue, category, date range, and maximum price.
- [x] Booking UI lets the user choose ticket quantity.
- [x] Disable booking for sold-out and already-started events.
- [x] My Bookings page for the signed-in user.
- [x] Show cancellation action only when cancellation is allowed.
- [x] Admin UI to create, update, and delete events, and add seats (host route calls require an admin JWT).
- [x] Responsive design with keyboard focus, reduced-motion support, empty states, and toast errors/success.
- [x] Add frontend tests for discovery/filtering, sold-out events, account menu/sign-out, and sign-in validation.
- [x] Capture event discovery, selected seat, and admin dashboard screenshots for the README.

## TDD, quality, and Git

- [ ] Follow a visible red-green-refactor sequence, especially for backend business logic.
- [x] Add meaningful automated tests for core behavior and failure cases (34 tests; coverage percentage has not been measured).
- [x] Include tests for auth, unique event code, ticket validation, no-past-event rule, booking totals, cancellation ownership/timing, double cancellation, seat restoration, and over-capacity booking rejection.
- [x] Add a concurrent booking stress test proving overselling cannot occur under simultaneous requests (10 requests for 5 seats; also verified it fails without the row lock).
- [ ] Keep code readable, maintainable, and documented where needed; apply SOLID principles appropriately.
- [ ] Commit frequently with descriptive messages that show the development progression.
- [ ] Add the required AI co-author trailer to every AI-assisted commit, with an honest message body.

## README and AI disclosure

- [x] Explain the project and its current architecture.
- [x] Document backend and frontend prerequisites, configuration, and local run instructions.
- [x] Include final application screenshots.
- [x] Include a test report with actual test results (see README: `mvnw test`, 35 passed, 0 failures/errors).
- [x] Add a section titled exactly `My AI Usage`.
- [ ] Name every AI tool used, describe how it was used, and reflect on its impact.
- [ ] Be prepared to explain AI use and decisions in the interview.
- [x] Put the assessment Codex chat history in root `prompts/` as visible user/assistant messages exported through the Codex `read_thread` API; redact only credentials, local file paths, and a network address.
- [x] Export the complete available assessment Codex conversation as visible user/assistant messages; disclose that pasted attachment bodies are not returned by the history API. Redact only credentials and local file paths as permitted.

## Submission

- [ ] Confirm this is a fresh repository for this kata and its first commit postdates receipt of the assessment.
- [ ] Submit either the public Git repository link or a Git bundle.
- [ ] For a bundle: commit all work, create it with `git bundle create <your-full-name>.bundle --all`, and verify it with `git bundle verify <your-full-name>.bundle`.
- [ ] Upload the bundle using the assessment's upload link, if submitting a bundle.
- [ ] Optional: deploy the application and include its live URL.

## Assessment integrity and stack note

- [ ] Do not submit copied code from other repositories/developers. Disclose and get guidance on reuse if applicable.
- [ ] The brief's core section lists Node.js/TypeScript, Python, or Ruby for the backend, while the later note says no fixed stack. Since this project uses Spring Boot, retain the written clarification/approval that Java is acceptable.

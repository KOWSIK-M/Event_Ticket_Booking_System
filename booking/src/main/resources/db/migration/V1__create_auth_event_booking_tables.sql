CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(32) NOT NULL DEFAULT 'USER'
);

CREATE TABLE events (
    id BIGSERIAL PRIMARY KEY,
    event_code VARCHAR(40) NOT NULL,
    name VARCHAR(255) NOT NULL,
    venue VARCHAR(255) NOT NULL,
    category VARCHAR(100) NOT NULL,
    date_time TIMESTAMP NOT NULL,
    ticket_price NUMERIC(10,2) NOT NULL CHECK (ticket_price >= 0),
    available_seats INTEGER NOT NULL CHECK (available_seats >= 0),
    CONSTRAINT uk_events_event_code UNIQUE (event_code)
);

CREATE TABLE bookings (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id),
    event_id BIGINT NOT NULL REFERENCES events(id),
    tickets INTEGER NOT NULL CHECK (tickets > 0),
    ticket_price_at_booking NUMERIC(10,2) NOT NULL,
    total_price NUMERIC(12,2) NOT NULL,
    booked_at TIMESTAMP NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('CONFIRMED', 'CANCELLED'))
);

CREATE INDEX ix_events_date_time ON events(date_time);
CREATE INDEX ix_bookings_user_booked_at ON bookings(user_id, booked_at DESC);

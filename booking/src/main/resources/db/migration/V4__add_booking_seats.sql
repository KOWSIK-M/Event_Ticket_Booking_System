CREATE TABLE booking_seats (
    booking_id BIGINT NOT NULL,
    seat_number VARCHAR(8) NOT NULL,
    CONSTRAINT pk_booking_seats PRIMARY KEY (booking_id, seat_number),
    CONSTRAINT fk_booking_seats_booking FOREIGN KEY (booking_id)
        REFERENCES bookings(id) ON DELETE CASCADE
);

CREATE INDEX ix_booking_seats_number ON booking_seats (seat_number);

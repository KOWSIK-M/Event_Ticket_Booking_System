package com.incubyte.booking.bookings.entity;

import com.incubyte.booking.common.audit.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "booking_seats", uniqueConstraints = @UniqueConstraint(
        name = "uk_booking_seats_booking_seat", columnNames = {"booking_id", "seat_number"}))
public class BookingSeat extends AuditableEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @Column(name = "seat_number", nullable = false, length = 8)
    private String seatNumber;

    protected BookingSeat() {
    }

    BookingSeat(Booking booking, String seatNumber) {
        this.booking = booking;
        this.seatNumber = seatNumber;
    }

    public Long getId() {
        return id;
    }

    public Booking getBooking() {
        return booking;
    }

    public String getSeatNumber() {
        return seatNumber;
    }
}

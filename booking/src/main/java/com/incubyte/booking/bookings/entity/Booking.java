package com.incubyte.booking.bookings.entity;

import com.incubyte.booking.auth.entity.User;
import com.incubyte.booking.common.audit.AuditableEntity;
import com.incubyte.booking.events.entity.Event;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "bookings")
public class Booking extends AuditableEntity {
    public enum Status { CONFIRMED, CANCELLED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @Column(nullable = false)
    private int tickets;

    @Column(name = "ticket_price_at_booking", nullable = false, precision = 10, scale = 2)
    private BigDecimal ticketPriceAtBooking;

    @Column(name = "total_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalPrice;

    @Column(name = "booked_at", nullable = false)
    private LocalDateTime bookedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status;

    @OneToMany(mappedBy = "booking", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("seatNumber ASC")
    private List<BookingSeat> seats = new ArrayList<>();

    protected Booking() {
    }

    public Booking(User user, Event event, int tickets, LocalDateTime bookedAt) {
        this(user, event, tickets, bookedAt, List.of());
    }

    public Booking(User user, Event event, int tickets, LocalDateTime bookedAt,
                   List<String> seatNumbers) {
        this.user = user;
        this.event = event;
        this.tickets = tickets;
        this.ticketPriceAtBooking = event.getTicketPrice();
        this.totalPrice = ticketPriceAtBooking.multiply(BigDecimal.valueOf(tickets));
        this.bookedAt = bookedAt;
        this.status = Status.CONFIRMED;
        seatNumbers.forEach(this::addSeat);
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public Event getEvent() { return event; }
    public int getTickets() { return tickets; }
    public BigDecimal getTicketPriceAtBooking() { return ticketPriceAtBooking; }
    public BigDecimal getTotalPrice() { return totalPrice; }
    public LocalDateTime getBookedAt() { return bookedAt; }
    public Status getStatus() { return status; }
    public List<String> getSeatNumbers() {
        return seats.stream().map(BookingSeat::getSeatNumber).toList();
    }

    public void cancel() {
        status = Status.CANCELLED;
    }

    private void addSeat(String seatNumber) {
        seats.add(new BookingSeat(this, seatNumber));
    }
}

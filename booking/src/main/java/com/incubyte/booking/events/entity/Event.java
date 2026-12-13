package com.incubyte.booking.events.entity;

import com.incubyte.booking.common.audit.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "events", uniqueConstraints = @UniqueConstraint(
        name = "uk_events_event_code", columnNames = "event_code"))
public class Event extends AuditableEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_code", nullable = false, length = 40)
    private String eventCode;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String venue;

    @Column(nullable = false)
    private String category;

    @Column(name = "date_time", nullable = false)
    private LocalDateTime dateTime;

    @Column(name = "ticket_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal ticketPrice;

    @Column(name = "available_seats", nullable = false)
    private int availableSeats;

    protected Event() {
    }

    public Event(String eventCode, String name, String venue, String category,
                 LocalDateTime dateTime, BigDecimal ticketPrice, int availableSeats) {
        this.eventCode = eventCode;
        this.name = name;
        this.venue = venue;
        this.category = category;
        this.dateTime = dateTime;
        this.ticketPrice = ticketPrice;
        this.availableSeats = availableSeats;
    }

    public Long getId() { return id; }
    public String getEventCode() { return eventCode; }
    public String getName() { return name; }
    public String getVenue() { return venue; }
    public String getCategory() { return category; }
    public LocalDateTime getDateTime() { return dateTime; }
    public BigDecimal getTicketPrice() { return ticketPrice; }
    public int getAvailableSeats() { return availableSeats; }

    public void update(String code, String name, String venue, String category,
                       LocalDateTime dateTime, BigDecimal ticketPrice, int availableSeats) {
        this.eventCode = code;
        this.name = name;
        this.venue = venue;
        this.category = category;
        this.dateTime = dateTime;
        this.ticketPrice = ticketPrice;
        this.availableSeats = availableSeats;
    }

    public void bookSeats(int seats) {
        if (seats > availableSeats) {
            throw new IllegalArgumentException("Not enough seats available");
        }
        availableSeats -= seats;
    }

    public void addSeats(int seats) {
        availableSeats += seats;
    }
}

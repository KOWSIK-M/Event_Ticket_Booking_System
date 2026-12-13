package com.incubyte.booking.bookings.entity;

import com.incubyte.booking.auth.entity.User;
import com.incubyte.booking.events.entity.Event;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity @Table(name="bookings")
public class Booking {
    public enum Status { CONFIRMED, CANCELLED }
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="user_id",nullable=false) private User user;
    @ManyToOne(optional=false,fetch=FetchType.EAGER) @JoinColumn(name="event_id",nullable=false) private Event event;
    @Column(nullable=false) private int tickets;
    @Column(name="ticket_price_at_booking",nullable=false,precision=10,scale=2) private BigDecimal ticketPriceAtBooking;
    @Column(name="total_price",nullable=false,precision=12,scale=2) private BigDecimal totalPrice;
    @Column(name="booked_at",nullable=false) private LocalDateTime bookedAt;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private Status status;
    @ElementCollection
    @CollectionTable(name="booking_seats", joinColumns=@JoinColumn(name="booking_id"))
    @Column(name="seat_number", nullable=false, length=8)
    private List<String> seatNumbers = new ArrayList<>();
    protected Booking() {}
    public Booking(User user,Event event,int tickets,LocalDateTime bookedAt){this(user,event,tickets,bookedAt,List.of());}
    public Booking(User user,Event event,int tickets,LocalDateTime bookedAt,List<String> seatNumbers){this.user=user;this.event=event;this.tickets=tickets;this.ticketPriceAtBooking=event.getTicketPrice();this.totalPrice=ticketPriceAtBooking.multiply(BigDecimal.valueOf(tickets));this.bookedAt=bookedAt;this.status=Status.CONFIRMED;this.seatNumbers=new ArrayList<>(seatNumbers);}
    public Long getId(){return id;} public User getUser(){return user;} public Event getEvent(){return event;} public int getTickets(){return tickets;} public BigDecimal getTicketPriceAtBooking(){return ticketPriceAtBooking;} public BigDecimal getTotalPrice(){return totalPrice;} public LocalDateTime getBookedAt(){return bookedAt;} public Status getStatus(){return status;} public List<String> getSeatNumbers(){return List.copyOf(seatNumbers);} public void cancel(){status=Status.CANCELLED;}
}

package com.incubyte.booking.bookings.dto;
import com.incubyte.booking.bookings.entity.Booking;
import com.incubyte.booking.events.dto.EventResponse;
import java.math.BigDecimal;
import java.time.LocalDateTime;
public record BookingResponse(Long id,EventResponse event,int tickets,BigDecimal ticketPriceAtBooking,BigDecimal totalPrice,LocalDateTime bookedAt,Booking.Status status) { public static BookingResponse from(Booking b){return new BookingResponse(b.getId(),EventResponse.from(b.getEvent()),b.getTickets(),b.getTicketPriceAtBooking(),b.getTotalPrice(),b.getBookedAt(),b.getStatus());} }

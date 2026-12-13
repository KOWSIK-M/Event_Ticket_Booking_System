package com.incubyte.booking.events.dto;

import com.incubyte.booking.events.entity.Event;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EventResponse(
    Long id,
    String eventCode,
    String name,
    String venue,
    String category,
    LocalDateTime dateTime,
    BigDecimal ticketPrice,
    int availableSeats) {
  public static EventResponse from(Event e) {
    return new EventResponse(
        e.getId(),
        e.getEventCode(),
        e.getName(),
        e.getVenue(),
        e.getCategory(),
        e.getDateTime(),
        e.getTicketPrice(),
        e.getAvailableSeats());
  }
}

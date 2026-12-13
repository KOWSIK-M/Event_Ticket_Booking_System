package com.incubyte.booking.bookings.dto;

import jakarta.validation.constraints.Positive;
import java.util.List;

public record BookRequest(@Positive int tickets, List<String> seatNumbers) {
  public BookRequest(int tickets) {
    this(tickets, List.of());
  }
}

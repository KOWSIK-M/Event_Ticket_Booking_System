package com.incubyte.booking.bookings.dto;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

public record BookRequest(
    @Positive int tickets, List<@NotBlank @Size(max = 8) String> seatNumbers) {
  public BookRequest(int tickets) {
    this(tickets, List.of());
  }
}

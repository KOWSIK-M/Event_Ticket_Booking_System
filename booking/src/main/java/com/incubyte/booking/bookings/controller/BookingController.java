package com.incubyte.booking.bookings.controller;

import com.incubyte.booking.bookings.dto.*;
import com.incubyte.booking.bookings.service.BookingService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
public class BookingController {
  private final BookingService service;

  public BookingController(BookingService service) {
    this.service = service;
  }

  @GetMapping("/api/events/{id}/seats")
  public SeatMapResponse seats(@PathVariable Long id) {
    return service.seatMap(id);
  }

  @PostMapping("/api/events/{id}/book")
  @ResponseStatus(HttpStatus.CREATED)
  public BookingResponse book(
      @PathVariable Long id, @Valid @RequestBody BookRequest request, Authentication auth) {
    return service.book(id, request.tickets(), request.seatNumbers(), auth.getName());
  }

  @PostMapping("/api/events/{id}/add-seats")
  @PreAuthorize("hasRole('ADMIN')")
  public void addSeats(@PathVariable Long id, @Valid @RequestBody AddSeatsRequest request) {
    service.addSeats(id, request.seats());
  }

  @GetMapping("/api/bookings/me")
  public List<BookingResponse> mine(Authentication auth) {
    return service.mine(auth.getName());
  }

  @PostMapping("/api/bookings/{id}/cancel")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void cancel(@PathVariable Long id, Authentication auth) {
    service.cancel(id, auth.getName());
  }
}

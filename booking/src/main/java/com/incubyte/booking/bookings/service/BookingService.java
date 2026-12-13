package com.incubyte.booking.bookings.service;

import com.incubyte.booking.auth.repository.UserRepository;
import com.incubyte.booking.bookings.dto.BookingResponse;
import com.incubyte.booking.bookings.dto.SeatMapResponse;
import com.incubyte.booking.bookings.entity.Booking;
import com.incubyte.booking.bookings.repository.BookingRepository;
import com.incubyte.booking.events.entity.Event;
import com.incubyte.booking.events.repository.EventRepository;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class BookingService {
  private final BookingRepository bookings;
  private final EventRepository events;
  private final UserRepository users;
  private final SeatMapService seatMaps;

  public BookingService(
      BookingRepository bookings,
      EventRepository events,
      UserRepository users,
      SeatMapService seatMaps) {
    this.bookings = bookings;
    this.events = events;
    this.users = users;
    this.seatMaps = seatMaps;
  }

  public BookingResponse book(Long eventId, int tickets, String email) {
    return book(eventId, tickets, List.of(), email);
  }

  public BookingResponse book(
      Long eventId, int tickets, List<String> requestedSeats, String email) {
    if (tickets < 1)
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tickets must be at least 1");
    Event event =
        events
            .findWithLockingById(eventId)
            .orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
    if (!event.getDateTime().isAfter(LocalDateTime.now()))
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Past events cannot be booked");
    if (tickets > event.getAvailableSeats())
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Not enough seats available");
    List<String> taken = bookings.findConfirmedSeatNumbersForEvent(eventId);
    int capacity =
        event.getAvailableSeats() + (int) bookings.countConfirmedTicketsForEvent(eventId);
    Set<String> valid = seatMaps.labelsForCapacity(capacity);
    List<String> seats =
        requestedSeats == null
            ? List.of()
            : requestedSeats.stream()
                .map(s -> s == null ? "" : s.trim().toUpperCase(Locale.ROOT))
                .toList();
    if (seats.isEmpty())
      seats = valid.stream().filter(s -> !taken.contains(s)).limit(tickets).toList();
    if (seats.size() != tickets)
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Choose exactly one seat for each ticket");
    if (new HashSet<>(seats).size() != seats.size())
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "A seat cannot be selected more than once");
    if (seats.stream().anyMatch(s -> !valid.contains(s)))
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "One or more selected seats do not exist");
    if (seats.stream().anyMatch(taken::contains))
      throw new ResponseStatusException(
          HttpStatus.CONFLICT,
          "One or more selected seats have just been booked. Choose different seats.");
    var user =
        users
            .findByEmailIgnoreCase(email)
            .orElseThrow(
                () -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
    event.bookSeats(tickets);
    return BookingResponse.from(
        bookings.save(new Booking(user, event, tickets, LocalDateTime.now(), seats)));
  }

  @Transactional(readOnly = true)
  public SeatMapResponse seatMap(Long eventId) {
    return seatMaps.getForEvent(eventId);
  }

  @Transactional(readOnly = true)
  public List<BookingResponse> mine(String email) {
    return bookings.findByUserEmailIgnoreCaseOrderByBookedAtDesc(email).stream()
        .map(BookingResponse::from)
        .toList();
  }

  public void cancel(Long bookingId, String email) {
    Booking booking =
        bookings
            .findWithLockingById(bookingId)
            .orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found"));
    if (!booking.getUser().getEmail().equalsIgnoreCase(email))
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the booking owner can cancel");
    if (booking.getStatus() == Booking.Status.CANCELLED)
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Booking is already cancelled");
    if (!booking.getEvent().getDateTime().isAfter(LocalDateTime.now()))
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "Booking can only be cancelled before the event starts");
    Event locked =
        events
            .findWithLockingById(booking.getEvent().getId())
            .orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
    locked.addSeats(booking.getTickets());
    booking.cancel();
  }

  public void addSeats(Long id, int seats) {
    if (seats < 1)
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Seats must be at least 1");
    Event event =
        events
            .findWithLockingById(id)
            .orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
    event.addSeats(seats);
  }
}

package com.incubyte.booking.bookings.service;

import com.incubyte.booking.bookings.dto.SeatMapResponse;
import com.incubyte.booking.bookings.dto.SeatResponse;
import com.incubyte.booking.bookings.repository.BookingRepository;
import com.incubyte.booking.events.entity.Event;
import com.incubyte.booking.events.repository.EventRepository;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SeatMapService {
  private static final int SEATS_PER_ROW = 10;

  private final EventRepository events;
  private final BookingRepository bookings;

  public SeatMapService(EventRepository events, BookingRepository bookings) {
    this.events = events;
    this.bookings = bookings;
  }

  @Transactional(readOnly = true)
  public SeatMapResponse getForEvent(Long eventId) {
    Event event =
        events
            .findById(eventId)
            .orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
    int capacity = event.getAvailableSeats() + (int) bookings.countConfirmedTicketsForEvent(eventId);
    List<String> bookedSeats = bookings.findConfirmedSeatNumbersForEvent(eventId);
    List<SeatResponse> seats =
        labelsForCapacity(capacity).stream()
            .map(label -> toSeatResponse(label, bookedSeats))
            .toList();

    int rows = (capacity + SEATS_PER_ROW - 1) / SEATS_PER_ROW;
    return new SeatMapResponse(eventId, rows, SEATS_PER_ROW, seats);
  }

  public Set<String> labelsForCapacity(int capacity) {
    Set<String> labels = new LinkedHashSet<>();
    for (int index = 0; index < capacity; index++) {
      String row = String.valueOf((char) ('A' + index / SEATS_PER_ROW));
      int seatInRow = index % SEATS_PER_ROW + 1;
      labels.add(row + seatInRow);
    }
    return labels;
  }

  private SeatResponse toSeatResponse(String label, List<String> bookedSeats) {
    int column = Integer.parseInt(label.replaceAll("\\D", ""));
    String row = label.replaceAll("\\d", "");
    return new SeatResponse(label, row, column, bookedSeats.contains(label));
  }
}

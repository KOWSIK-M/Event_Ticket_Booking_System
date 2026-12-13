package com.incubyte.booking.events.service;

import com.incubyte.booking.events.dto.EventRequest;
import com.incubyte.booking.events.dto.EventResponse;
import com.incubyte.booking.events.entity.Event;
import com.incubyte.booking.events.repository.EventRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class EventService {
  private static final BigDecimal DEFAULT_MAX_PRICE = new BigDecimal("999999999");
  private static final int DEFAULT_SEARCH_YEARS = 5;

  private final EventRepository events;

  public EventService(EventRepository events) {
    this.events = events;
  }

  public EventResponse create(EventRequest request) {
    String eventCode = request.eventCode().trim();
    if (events.existsByEventCodeIgnoreCase(eventCode)) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Event code already exists");
    }

    Event event =
        new Event(
            eventCode,
            request.name().trim(),
            request.venue().trim(),
            request.category().trim(),
            request.dateTime(),
            request.ticketPrice(),
            request.availableSeats());
    return EventResponse.from(events.save(event));
  }

  @Transactional(readOnly = true)
  public List<EventResponse> upcoming() {
    return events.findByDateTimeAfterOrderByDateTimeAsc(LocalDateTime.now()).stream()
        .map(EventResponse::from)
        .toList();
  }

  @Transactional(readOnly = true)
  public List<EventResponse> allForAdmin() {
    return events.findAllByOrderByDateTimeAsc().stream().map(EventResponse::from).toList();
  }

  @Transactional(readOnly = true)
  public List<EventResponse> search(
      String name,
      String venue,
      String category,
      LocalDateTime from,
      LocalDateTime to,
      BigDecimal minimumPrice,
      BigDecimal maximumPrice) {
    LocalDateTime start = from == null ? LocalDateTime.now() : from;
    LocalDateTime end = to == null ? start.plusYears(DEFAULT_SEARCH_YEARS) : to;
    BigDecimal minimum = minimumPrice == null ? BigDecimal.ZERO : minimumPrice;
    BigDecimal maximum = maximumPrice == null ? DEFAULT_MAX_PRICE : maximumPrice;

    return events
        .findByNameContainingIgnoreCaseAndVenueContainingIgnoreCaseAndCategoryContainingIgnoreCaseAndDateTimeBetweenAndTicketPriceBetweenOrderByDateTimeAsc(
            valueOrEmpty(name),
            valueOrEmpty(venue),
            valueOrEmpty(category),
            start,
            end,
            minimum,
            maximum)
        .stream()
        .map(EventResponse::from)
        .toList();
  }

  public EventResponse update(Long id, EventRequest request) {
    String eventCode = request.eventCode().trim();
    if (events.existsByEventCodeIgnoreCaseAndIdNot(eventCode, id)) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Event code already exists");
    }

    Event event = findEvent(id);
    event.update(
        eventCode,
        request.name().trim(),
        request.venue().trim(),
        request.category().trim(),
        request.dateTime(),
        request.ticketPrice(),
        request.availableSeats());
    return EventResponse.from(event);
  }

  public void delete(Long id) {
    if (!events.existsById(id)) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found");
    }
    events.deleteById(id);
  }

  public void addSeats(Long id, int seats) {
    findLockedEvent(id).addSeats(seats);
  }

  private Event findEvent(Long id) {
    return events
        .findById(id)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
  }

  private Event findLockedEvent(Long id) {
    return events
        .findWithLockingById(id)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
  }

  private String valueOrEmpty(String value) {
    return value == null ? "" : value;
  }
}

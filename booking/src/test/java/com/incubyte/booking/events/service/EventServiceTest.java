package com.incubyte.booking.events.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.incubyte.booking.events.dto.EventRequest;
import com.incubyte.booking.events.entity.Event;
import com.incubyte.booking.events.repository.EventRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class EventServiceTest {
  @Mock EventRepository events;
  @InjectMocks EventService service;

  @Test
  void createTrimsEventCodeAndPersistsDetails() {
    EventRequest request = request("  NIGHT-01 ", "Night Market", 45);
    when(events.existsByEventCodeIgnoreCase("NIGHT-01")).thenReturn(false);
    when(events.save(any(Event.class))).thenAnswer(invocation -> invocation.getArgument(0));

    var result = service.create(request);

    assertEquals("NIGHT-01", result.eventCode());
    assertEquals("Night Market", result.name());
    assertEquals(45, result.availableSeats());
  }

  @Test
  void createRejectsDuplicateCodeWithoutSaving() {
    when(events.existsByEventCodeIgnoreCase("NIGHT-01")).thenReturn(true);

    ResponseStatusException error =
        assertThrows(
            ResponseStatusException.class,
            () -> service.create(request("NIGHT-01", "Night Market", 45)));

    assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
    verify(events, never()).save(any());
  }

  @Test
  void updateRejectsCodeOwnedByAnotherEvent() {
    when(events.existsByEventCodeIgnoreCaseAndIdNot("NIGHT-02", 7L)).thenReturn(true);

    ResponseStatusException error =
        assertThrows(
            ResponseStatusException.class,
            () -> service.update(7L, request("NIGHT-02", "Another", 10)));

    assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
    verify(events, never()).findById(any());
  }

  @Test
  void updateChangesEventFieldsWhenCodeIsAvailable() {
    Event event =
        new Event(
            "NIGHT-01",
            "Old title",
            "Old venue",
            "Music",
            LocalDateTime.now().plusDays(5),
            new BigDecimal("10.00"),
            12);
    when(events.existsByEventCodeIgnoreCaseAndIdNot("NIGHT-02", 7L)).thenReturn(false);
    when(events.findById(7L)).thenReturn(Optional.of(event));

    var result = service.update(7L, request("NIGHT-02", "New title", 50));

    assertEquals("NIGHT-02", result.eventCode());
    assertEquals("New title", result.name());
    assertEquals(50, result.availableSeats());
  }

  @Test
  void upcomingReturnsRepositoryEventsInResponseForm() {
    Event event =
        new Event(
            "NIGHT-01",
            "Night Market",
            "Main Hall",
            "Music",
            LocalDateTime.now().plusDays(5),
            new BigDecimal("10.00"),
            12);
    when(events.findByDateTimeAfterOrderByDateTimeAsc(any())).thenReturn(List.of(event));

    var result = service.upcoming();

    assertEquals(1, result.size());
    assertEquals("Night Market", result.get(0).name());
  }

  @Test
  void deleteReturnsNotFoundForMissingEvent() {
    when(events.existsById(7L)).thenReturn(false);

    ResponseStatusException error =
        assertThrows(ResponseStatusException.class, () -> service.delete(7L));

    assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    verify(events, never()).deleteById(any());
  }

  private EventRequest request(String code, String name, int seats) {
    return new EventRequest(
        code,
        name,
        "Main Hall",
        "Music",
        LocalDateTime.now().plusDays(3),
        new BigDecimal("10.00"),
        seats);
  }
}

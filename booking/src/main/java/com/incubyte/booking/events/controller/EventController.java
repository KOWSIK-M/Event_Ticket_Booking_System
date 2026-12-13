package com.incubyte.booking.events.controller;

import com.incubyte.booking.events.dto.*;
import com.incubyte.booking.events.service.EventService;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/events")
public class EventController {
  private final EventService service;

  public EventController(EventService service) {
    this.service = service;
  }

  @GetMapping
  public List<EventResponse> upcoming() {
    return service.upcoming();
  }

  @GetMapping("/manage")
  @PreAuthorize("hasRole('ADMIN')")
  public List<EventResponse> allForAdmin() {
    return service.allForAdmin();
  }

  @GetMapping("/search")
  public List<EventResponse> search(
      @RequestParam(required = false) String name,
      @RequestParam(required = false) String venue,
      @RequestParam(required = false) String category,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
          LocalDateTime from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
          LocalDateTime to,
      @RequestParam(required = false) BigDecimal minPrice,
      @RequestParam(required = false) BigDecimal maxPrice) {
    return service.search(name, venue, category, from, to, minPrice, maxPrice);
  }

  @PostMapping
  @PreAuthorize("hasRole('ADMIN')")
  public EventResponse create(@Valid @RequestBody EventRequest request) {
    return service.create(request);
  }

  @PutMapping("/{id}")
  @PreAuthorize("hasRole('ADMIN')")
  public EventResponse update(@PathVariable Long id, @Valid @RequestBody EventRequest request) {
    return service.update(id, request);
  }

  @DeleteMapping("/{id}")
  @PreAuthorize("hasRole('ADMIN')")
  public void delete(@PathVariable Long id) {
    service.delete(id);
  }
}

package com.incubyte.booking.bookings.dto;

import java.util.List;

public record SeatMapResponse(Long eventId, int rows, int columns, List<SeatResponse> seats) {}

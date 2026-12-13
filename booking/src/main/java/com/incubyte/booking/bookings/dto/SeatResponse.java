package com.incubyte.booking.bookings.dto;

public record SeatResponse(String seatNumber, String row, int column, boolean booked) {}

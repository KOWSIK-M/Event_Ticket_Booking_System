package com.incubyte.booking.bookings.dto;

import jakarta.validation.constraints.Positive;

public record AddSeatsRequest(@Positive int seats) {}

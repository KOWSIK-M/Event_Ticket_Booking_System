package com.incubyte.booking.bookings.dto;
import jakarta.validation.constraints.Positive;
public record BookRequest(@Positive int tickets) {}

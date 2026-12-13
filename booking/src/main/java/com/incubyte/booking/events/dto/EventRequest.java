package com.incubyte.booking.events.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EventRequest(
    @NotBlank @Size(max = 40) String eventCode,
    @NotBlank String name,
    @NotBlank String venue,
    @NotBlank String category,
    @NotNull LocalDateTime dateTime,
    @NotNull @DecimalMin("0.00") BigDecimal ticketPrice,
    @PositiveOrZero int availableSeats) {}

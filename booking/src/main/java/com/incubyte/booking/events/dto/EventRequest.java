package com.incubyte.booking.events.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EventRequest(
    @NotBlank @Size(max = 40) String eventCode,
    @NotBlank @Size(max = 255) String name,
    @NotBlank @Size(max = 255) String venue,
    @NotBlank @Size(max = 100) String category,
    @NotNull LocalDateTime dateTime,
    @NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal ticketPrice,
    @PositiveOrZero int availableSeats) {}

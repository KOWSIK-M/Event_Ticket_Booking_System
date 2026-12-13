package com.incubyte.booking.auth.dto;

import com.incubyte.booking.bookings.dto.AddSeatsRequest;
import com.incubyte.booking.bookings.dto.BookRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RequestValidationTest {
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void registerRequiresValidEmailAndMinimumPasswordLength() {
        var request = new RegisterRequest("not-an-email", "short");
        var violations = validator.validate(request);
        assertFalse(violations.isEmpty());
    }

    @Test
    void bookingAndSeatAdditionRequirePositiveWholeNumbers() {
        assertFalse(validator.validate(new BookRequest(0)).isEmpty());
        assertFalse(validator.validate(new AddSeatsRequest(-3)).isEmpty());
        assertTrue(validator.validate(new BookRequest(2)).isEmpty());
        assertTrue(validator.validate(new AddSeatsRequest(10)).isEmpty());
    }

}

package com.incubyte.booking.bookings.service;

import com.incubyte.booking.auth.entity.User;
import com.incubyte.booking.auth.repository.UserRepository;
import com.incubyte.booking.bookings.entity.Booking;
import com.incubyte.booking.bookings.repository.BookingRepository;
import com.incubyte.booking.events.entity.Event;
import com.incubyte.booking.events.repository.EventRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {
    @Mock BookingRepository bookings;
    @Mock EventRepository events;
    @Mock UserRepository users;
    @InjectMocks BookingService service;

    @Test
    void bookDecreasesSeatsAndStoresPriceSnapshotAndTotal() {
        Event event = event(LocalDateTime.now().plusDays(2), 8);
        User user = new User("sam@example.com", "hash");
        when(events.findWithLockingById(3L)).thenReturn(Optional.of(event));
        when(users.findByEmailIgnoreCase("sam@example.com")).thenReturn(Optional.of(user));
        when(bookings.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.book(3L, 3, "sam@example.com");

        assertEquals(5, event.getAvailableSeats());
        assertEquals(3, response.tickets());
        assertEquals(new BigDecimal("25.00"), response.ticketPriceAtBooking());
        assertEquals(new BigDecimal("75.00"), response.totalPrice());
        assertEquals(Booking.Status.CONFIRMED, response.status());
    }

    @Test
    void bookRejectsZeroOrNegativeTicketCountBeforeLoadingEvent() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.book(3L, 0, "sam@example.com"));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verifyNoInteractions(events, users, bookings);
    }

    @Test
    void bookRejectsPastEventWithoutChangingSeats() {
        Event event = event(LocalDateTime.now().minusMinutes(1), 8);
        when(events.findWithLockingById(3L)).thenReturn(Optional.of(event));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.book(3L, 2, "sam@example.com"));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertEquals(8, event.getAvailableSeats());
        verifyNoInteractions(users, bookings);
    }

    @Test
    void bookRejectsQuantityAboveAvailabilityWithoutChangingSeats() {
        Event event = event(LocalDateTime.now().plusDays(2), 1);
        when(events.findWithLockingById(3L)).thenReturn(Optional.of(event));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.book(3L, 2, "sam@example.com"));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertEquals(1, event.getAvailableSeats());
        verifyNoInteractions(users, bookings);
    }

    @Test
    void cancelRestoresSeatsAndMarksBookingCancelled() {
        Event event = event(LocalDateTime.now().plusDays(2), 5);
        User user = new User("sam@example.com", "hash");
        Booking booking = new Booking(user, event, 2, LocalDateTime.now().minusHours(1));
        event.bookSeats(2);
        when(bookings.findWithLockingById(7L)).thenReturn(Optional.of(booking));
        when(events.findWithLockingById(isNull())).thenReturn(Optional.of(event));

        service.cancel(7L, "SAM@example.com");

        assertEquals(Booking.Status.CANCELLED, booking.getStatus());
        assertEquals(5, event.getAvailableSeats());
    }

    @Test
    void cancelRejectsAnotherUsersBookingWithoutRestoringSeats() {
        Event event = event(LocalDateTime.now().plusDays(2), 5);
        Booking booking = new Booking(new User("owner@example.com", "hash"), event, 2, LocalDateTime.now());
        when(bookings.findWithLockingById(7L)).thenReturn(Optional.of(booking));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.cancel(7L, "other@example.com"));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
        assertEquals(Booking.Status.CONFIRMED, booking.getStatus());
        assertEquals(5, event.getAvailableSeats());
        verifyNoInteractions(events);
    }

    @Test
    void cancelRejectsSecondCancellation() {
        Event event = event(LocalDateTime.now().plusDays(2), 5);
        Booking booking = new Booking(new User("sam@example.com", "hash"), event, 2, LocalDateTime.now());
        booking.cancel();
        when(bookings.findWithLockingById(7L)).thenReturn(Optional.of(booking));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.cancel(7L, "sam@example.com"));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verifyNoInteractions(events);
    }

    @Test
    void cancelRejectsAfterEventStarts() {
        Event event = event(LocalDateTime.now().minusSeconds(1), 5);
        Booking booking = new Booking(new User("sam@example.com", "hash"), event, 2, LocalDateTime.now().minusDays(1));
        when(bookings.findWithLockingById(7L)).thenReturn(Optional.of(booking));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.cancel(7L, "sam@example.com"));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertEquals(5, event.getAvailableSeats());
        verifyNoInteractions(events);
    }

    @Test
    void addSeatsRejectsNonPositiveAmount() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.addSeats(3L, 0));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verifyNoInteractions(events);
    }

    private Event event(LocalDateTime start, int seats) {
        return new Event("NIGHT-01", "Night Market", "Main Hall", "Music", start,
                new BigDecimal("25.00"), seats);
    }
}

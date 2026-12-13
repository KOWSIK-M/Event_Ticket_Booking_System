package com.incubyte.booking.bookings;

import com.incubyte.booking.auth.entity.User;
import com.incubyte.booking.auth.repository.UserRepository;
import com.incubyte.booking.bookings.entity.Booking;
import com.incubyte.booking.bookings.repository.BookingRepository;
import com.incubyte.booking.bookings.service.BookingService;
import com.incubyte.booking.events.entity.Event;
import com.incubyte.booking.events.repository.EventRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class BookingConcurrencyTest {
    private static final int AVAILABLE_SEATS = 5;
    private static final int SIMULTANEOUS_REQUESTS = 10;

    @Autowired private BookingService bookingService;
    @Autowired private UserRepository users;
    @Autowired private EventRepository events;
    @Autowired private BookingRepository bookings;

    @Test
    void simultaneousBookingsCannotSellMoreTicketsThanAvailableSeats() throws Exception {
        String uniqueKey = UUID.randomUUID().toString().substring(0, 8);
        String email = "concurrent-" + uniqueKey + "@example.com";
        User user = users.saveAndFlush(new User(email, "bcrypt-hash"));
        Event event = events.saveAndFlush(new Event("RACE-" + uniqueKey, "Concurrent Event", "Test Hall",
                "Music", LocalDateTime.now().plusDays(2), new BigDecimal("20.00"), AVAILABLE_SEATS));

        ExecutorService executor = Executors.newFixedThreadPool(SIMULTANEOUS_REQUESTS);
        CountDownLatch ready = new CountDownLatch(SIMULTANEOUS_REQUESTS);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<BookingAttempt>> attempts = new ArrayList<>();

        try {
            for (int request = 0; request < SIMULTANEOUS_REQUESTS; request++) {
                attempts.add(executor.submit(() -> {
                    ready.countDown();
                    if (!start.await(10, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("Concurrent booking requests did not reach the start gate");
                    }
                    try {
                        bookingService.book(event.getId(), 1, email);
                        return BookingAttempt.CONFIRMED;
                    } catch (ResponseStatusException exception) {
                        if (exception.getStatusCode().value() == 409) {
                            return BookingAttempt.REJECTED;
                        }
                        throw exception;
                    }
                }));
            }

            assertTrue(ready.await(10, TimeUnit.SECONDS), "All requests should be ready before release");
            start.countDown();

            long confirmed = 0;
            long rejected = 0;
            for (Future<BookingAttempt> attempt : attempts) {
                if (attempt.get(30, TimeUnit.SECONDS) == BookingAttempt.CONFIRMED) {
                    confirmed++;
                } else {
                    rejected++;
                }
            }

            assertEquals(AVAILABLE_SEATS, confirmed);
            assertEquals(SIMULTANEOUS_REQUESTS - AVAILABLE_SEATS, rejected);
            assertEquals(AVAILABLE_SEATS, bookings.countConfirmedTicketsForEvent(event.getId()));
            assertEquals(0, events.findById(event.getId()).orElseThrow().getAvailableSeats());
        } finally {
            start.countDown();
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS), "Booking workers should stop");

            List<Booking> eventBookings = bookings.findByUserEmailIgnoreCaseOrderByBookedAtDesc(email);
            bookings.deleteAll(eventBookings);
            events.deleteById(event.getId());
            users.deleteById(user.getId());
        }
    }

    private enum BookingAttempt {
        CONFIRMED,
        REJECTED
    }
}

package com.incubyte.booking.bookings.service;
import com.incubyte.booking.auth.repository.UserRepository;
import com.incubyte.booking.bookings.dto.*;
import com.incubyte.booking.bookings.entity.Booking;
import com.incubyte.booking.bookings.repository.BookingRepository;
import com.incubyte.booking.events.entity.Event;
import com.incubyte.booking.events.repository.EventRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;
import java.util.List;
@Service @Transactional
public class BookingService {
 private final BookingRepository bookings; private final EventRepository events; private final UserRepository users;
 public BookingService(BookingRepository bookings,EventRepository events,UserRepository users){this.bookings=bookings;this.events=events;this.users=users;}
 public BookingResponse book(Long eventId,int tickets,String email){if(tickets<1)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Tickets must be at least 1");Event event=events.findWithLockingById(eventId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Event not found"));if(!event.getDateTime().isAfter(LocalDateTime.now()))throw new ResponseStatusException(HttpStatus.CONFLICT,"Past events cannot be booked");if(tickets>event.getAvailableSeats())throw new ResponseStatusException(HttpStatus.CONFLICT,"Not enough seats available");var user=users.findByEmailIgnoreCase(email).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"User not found"));event.bookSeats(tickets);return BookingResponse.from(bookings.save(new Booking(user,event,tickets,LocalDateTime.now())));}
 @Transactional(readOnly=true) public List<BookingResponse> mine(String email){return bookings.findByUserEmailIgnoreCaseOrderByBookedAtDesc(email).stream().map(BookingResponse::from).toList();}
 public void cancel(Long bookingId,String email){Booking booking=bookings.findWithLockingById(bookingId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Booking not found"));if(!booking.getUser().getEmail().equalsIgnoreCase(email))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Only the booking owner can cancel");if(booking.getStatus()==Booking.Status.CANCELLED)throw new ResponseStatusException(HttpStatus.CONFLICT,"Booking is already cancelled");if(!booking.getEvent().getDateTime().isAfter(LocalDateTime.now()))throw new ResponseStatusException(HttpStatus.CONFLICT,"Booking can only be cancelled before the event starts");Event locked=events.findWithLockingById(booking.getEvent().getId()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Event not found"));locked.addSeats(booking.getTickets());booking.cancel();}
 public void addSeats(Long id,int seats){if(seats<1)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Seats must be at least 1");Event event=events.findWithLockingById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Event not found"));event.addSeats(seats);}
}


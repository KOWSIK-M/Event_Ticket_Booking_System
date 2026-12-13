package com.incubyte.booking.bookings.repository;

import com.incubyte.booking.bookings.entity.Booking;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingRepository extends JpaRepository<Booking, Long> {
  List<Booking> findByUserEmailIgnoreCaseOrderByBookedAtDesc(String email);

  @Query(
      "select coalesce(sum(b.tickets), 0) from Booking b where b.event.id=:eventId and"
          + " b.status=com.incubyte.booking.bookings.entity.Booking.Status.CONFIRMED")
  long countConfirmedTicketsForEvent(@Param("eventId") Long eventId);

  @Query(
      "select distinct seat.seatNumber from Booking b join b.seats seat where b.event.id=:eventId"
          + " and b.status=com.incubyte.booking.bookings.entity.Booking.Status.CONFIRMED")
  List<String> findConfirmedSeatNumbersForEvent(@Param("eventId") Long eventId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select b from Booking b where b.id=:id")
  Optional<Booking> findWithLockingById(@Param("id") Long id);
}

package com.incubyte.booking.bookings.repository;
import com.incubyte.booking.bookings.entity.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
public interface BookingRepository extends JpaRepository<Booking,Long> {
 List<Booking> findByUserEmailIgnoreCaseOrderByBookedAtDesc(String email);
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select b from Booking b where b.id=:id") Optional<Booking> findWithLockingById(@Param("id") Long id);
}

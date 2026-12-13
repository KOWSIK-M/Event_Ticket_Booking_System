package com.incubyte.booking.events.repository;

import com.incubyte.booking.events.entity.Event;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EventRepository extends JpaRepository<Event, Long> {
  boolean existsByEventCodeIgnoreCase(String code);

  boolean existsByEventCodeIgnoreCaseAndIdNot(String code, Long id);

  List<Event> findByDateTimeAfterOrderByDateTimeAsc(LocalDateTime after);

  List<Event> findAllByOrderByDateTimeAsc();

  List<Event>
      findByNameContainingIgnoreCaseAndVenueContainingIgnoreCaseAndCategoryContainingIgnoreCaseAndDateTimeBetweenAndTicketPriceBetweenOrderByDateTimeAsc(
          String name,
          String venue,
          String category,
          LocalDateTime start,
          LocalDateTime end,
          BigDecimal min,
          BigDecimal max);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select e from Event e where e.id=:id")
  Optional<Event> findWithLockingById(@Param("id") Long id);
}

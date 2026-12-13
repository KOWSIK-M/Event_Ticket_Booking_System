package com.incubyte.booking.events.service;
import com.incubyte.booking.events.dto.*;
import com.incubyte.booking.events.entity.Event;
import com.incubyte.booking.events.repository.EventRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
@Service @Transactional
public class EventService {
 private final EventRepository events;
 public EventService(EventRepository events){this.events=events;}
 public EventResponse create(EventRequest r){if(events.existsByEventCodeIgnoreCase(r.eventCode().trim()))throw new ResponseStatusException(HttpStatus.CONFLICT,"Event code already exists");return EventResponse.from(events.save(new Event(r.eventCode().trim(),r.name().trim(),r.venue().trim(),r.category().trim(),r.dateTime(),r.ticketPrice(),r.availableSeats())));}
 @Transactional(readOnly=true) public List<EventResponse> upcoming(){return events.findByDateTimeAfterOrderByDateTimeAsc(LocalDateTime.now()).stream().map(EventResponse::from).toList();}
 @Transactional(readOnly=true) public List<EventResponse> allForAdmin(){return events.findAllByOrderByDateTimeAsc().stream().map(EventResponse::from).toList();}
 @Transactional(readOnly=true) public List<EventResponse> search(String name,String venue,String category,LocalDateTime from,LocalDateTime to,BigDecimal min,BigDecimal max){return events.findByNameContainingIgnoreCaseAndVenueContainingIgnoreCaseAndCategoryContainingIgnoreCaseAndDateTimeBetweenAndTicketPriceBetweenOrderByDateTimeAsc(val(name),val(venue),val(category),from==null?LocalDateTime.now():from,to==null?LocalDateTime.now().plusYears(5):to,min==null?BigDecimal.ZERO:min,max==null?new BigDecimal("999999999"):max).stream().map(EventResponse::from).toList();}
 public EventResponse update(Long id,EventRequest r){if(events.existsByEventCodeIgnoreCaseAndIdNot(r.eventCode().trim(),id))throw new ResponseStatusException(HttpStatus.CONFLICT,"Event code already exists");Event e=events.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Event not found"));e.update(r.eventCode().trim(),r.name().trim(),r.venue().trim(),r.category().trim(),r.dateTime(),r.ticketPrice(),r.availableSeats());return EventResponse.from(e);}
 public void delete(Long id){if(!events.existsById(id))throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Event not found");events.deleteById(id);}
 public void addSeats(Long id,int seats){Event e=events.findWithLockingById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Event not found"));e.addSeats(seats);}
 private String val(String s){return s==null?"":s;}
}

package com.hitesh.tickets.booking;

import com.hitesh.tickets.audit.AuditService;
import com.hitesh.tickets.auth.User;
import com.hitesh.tickets.auth.UserRepository;
import com.hitesh.tickets.booking.dto.BookingResponse;
import com.hitesh.tickets.common.NotFoundException;
import com.hitesh.tickets.common.UnauthorizedException;
import com.hitesh.tickets.event.Event;
import com.hitesh.tickets.event.EventRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Transactional booking workflows using row-level locking on events. */
@Service
public class BookingService {

	private final BookingRepository bookingRepository;
	private final EventRepository eventRepository;
	private final UserRepository userRepository;
	private final AuditService auditService;
	private final Clock clock;

	public BookingService(
			BookingRepository bookingRepository,
			EventRepository eventRepository,
			UserRepository userRepository,
			AuditService auditService,
			Clock clock) {
		this.bookingRepository = bookingRepository;
		this.eventRepository = eventRepository;
		this.userRepository = userRepository;
		this.auditService = auditService;
		this.clock = clock;
	}

	/** Reserves seats under a PESSIMISTIC_WRITE lock and persists a price-snapshotted booking. */
	@Transactional
	public BookingResponse book(Long eventId, Long userId, int tickets) {
		Instant now = clock.instant();
		Event event = eventRepository.findByIdForUpdate(eventId)
			.orElseThrow(() -> new NotFoundException("Event not found"));
		event.reserve(tickets, now);
		User user = userRepository.findById(userId)
			.orElseThrow(() -> new UnauthorizedException("User not found"));
		Booking saved = bookingRepository.save(Booking.confirm(user, event, tickets, now));
		auditService.record(
			userId,
			"BOOKING_CREATE",
			"BOOKING",
			saved.getId(),
			"eventId=" + event.getId() + ",tickets=" + tickets + ",totalPrice=" + saved.getTotalPrice());
		return BookingResponse.from(saved);
	}

	@Transactional(readOnly = true)
	public List<BookingResponse> listForUser(Long userId) {
		return bookingRepository.findAllByUserIdWithEvent(userId).stream()
			.map(BookingResponse::from)
			.toList();
	}

	/** Cancels an owner's booking before event start and returns seats under pessimistic locks. */
	@Transactional
	public BookingResponse cancel(Long bookingId, Long userId) {
		Booking booking = bookingRepository.findByIdForUpdate(bookingId)
			.orElseThrow(() -> new NotFoundException("Booking not found"));
		if (!booking.getUser().getId().equals(userId)) {
			throw new AccessDeniedException("Access denied");
		}
		Event event = eventRepository.findByIdForUpdate(booking.getEvent().getId())
			.orElseThrow(() -> new NotFoundException("Event not found"));
		Instant now = clock.instant();
		booking.cancel(now);
		event.addSeats(booking.getTickets(), now);
		auditService.record(
			userId,
			"BOOKING_CANCEL",
			"BOOKING",
			booking.getId(),
			"eventId=" + event.getId() + ",returnedSeats=" + booking.getTickets());
		return BookingResponse.from(booking);
	}

}
